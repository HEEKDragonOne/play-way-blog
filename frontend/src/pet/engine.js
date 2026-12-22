import { MESSAGE_POOLS } from './config'

/** 桌面宠物规则引擎：动画队列、规则匹配与状态型交互 */

function cmp(value, operator, target) {
  switch (operator) {
    case '=': case '==': return value === target
    case '!=': return value !== target
    case '>': return value > target
    case '>=': return value >= target
    case '<': return value < target
    case '<=': return value <= target
    default: return true
  }
}

function pick(arr) {
  if (!Array.isArray(arr) || arr.length === 0) return undefined
  return arr[Math.floor(Math.random() * arr.length)]
}

export class PetEngine {
  constructor(config, hooks = {}) {
    this.config = config
    this.hooks = hooks
    this.rules = config.rules.map((r) => ({ ...r }))
    this.animations = config.animations
    this.messages = { ...MESSAGE_POOLS, ...(config.messages || {}) }

    this.currentAnim = 'idle'
    this.animElapsed = 0
    this.pendingAnim = null
    this.keyframe = null

    this.cooldowns = Object.create(null)
    this.eventHistory = []
    this.ruleHistory = []
    this.activeStates = new Map()
    this.sustain = Object.create(null)
    this.exitSustain = Object.create(null)

    this.lastMouseMoveAt = performance.now()
    this.nextRandomTimerAt = this.scheduleRandomTimer()
    this.idleFired = false
    this.stillFired = false
    this.pomodoro = null
    this.enabled = true
  }

  /** 后台配置变更时热更新规则与台词，不重建实例以免打断当前动画 */
  updateConfig(config) {
    if (!config) return
    if (Array.isArray(config.rules)) {
      this.rules = config.rules.map((r) => ({ ...r }))
      this.cooldowns = Object.create(null)
      this.sustain = Object.create(null)
      this.exitSustain = Object.create(null)
      this.activeStates.clear()
      this.nextRandomTimerAt = this.scheduleRandomTimer()
    }
    if (config.messages && typeof config.messages === 'object') {
      this.messages = { ...MESSAGE_POOLS, ...config.messages }
    }
  }

  /* ---------------- 动画队列 ---------------- */

  scheduleRandomTimer() {
    const rule = this.rules.find((r) => r.enabled && r.conditions.some((c) => c.type === 'randomTimer'))
    if (!rule) return Infinity
    const cond = rule.conditions.find((c) => c.type === 'randomTimer')
    const min = cond.minMs ?? 8000
    const max = cond.maxMs ?? 20000
    return performance.now() + min + Math.random() * Math.max(0, max - min)
  }

  play(name, interrupt = false) {
    const anim = this.animations[name]
    if (!anim) return

    // 关键帧动画连续驱动，不参与排队
    if (anim.type === 'keyframe') {
      this.keyframe = { anim: name, progress: 0 }
      this.hooks.onKeyframe?.(name, 0)
      return
    }

    if (interrupt || this.currentAnim === 'idle' || this.animations[this.currentAnim]?.type === 'default') {
      this.currentAnim = name
      this.animElapsed = 0
      this.hooks.onAnimation?.(name)
    } else {
      // 等待期间连续来多个请求，只记住最后一个
      this.pendingAnim = name
    }
  }

  settle() {
    const next = this.pendingAnim || 'idle'
    this.pendingAnim = null
    this.currentAnim = next
    this.animElapsed = 0
    this.hooks.onAnimation?.(next)
  }

  advanceAnim(dt) {
    const anim = this.animations[this.currentAnim]
    if (!anim) return
    this.animElapsed += dt * 1000
    if (anim.type === 'once') {
      if (this.animElapsed >= (anim.durationMs ?? 900)) this.settle()
    } else if (anim.type === 'loop') {
      // 跑动动画由位移状态机负责切走，不能被这里的兜底打断
      if (anim.hold) return
      // 网页适配：循环动画最多保持 8 秒，避免无规则切走时卡死
      if (this.animElapsed >= 8000) this.settle()
    }
  }

  /* ---------------- 事件与规则匹配 ---------------- */

  fieldValue(field, event, ctx) {
    switch (field) {
      case 'distanceToPetCenter': return ctx.distanceToPetCenter ?? event.distanceToPetCenter ?? Infinity
      case 'insidePet': return event.insidePet ?? false
      case 'stillDurationMs': return event.stillDurationMs ?? 0
      case 'dragDistance': return event.dragDistance ?? 0
      case 'mouseAngleProgress': return event.mouseAngleProgress ?? 0
      case 'threatLevel': return event.threatLevel ?? 0
      case 'threatType': return event.threatType ?? ''
      case 'currentHour': return new Date().getHours()
      default: return undefined
    }
  }

  matchFilters(condition, event, ctx) {
    if (!condition) return false
    for (const f of condition.filters || []) {
      const v = this.fieldValue(f.field, event, ctx)
      if (v === undefined || !cmp(v, f.operator, f.value)) return false
    }
    return true
  }

  emit(type, payload = {}, ctx = {}) {
    if (!this.enabled) return
    const event = { type, at: Date.now(), ...payload }
    this.eventHistory.unshift(event)
    if (this.eventHistory.length > 12) this.eventHistory.length = 12
    this.hooks.onEvent?.(event)

    const now = performance.now()
    const candidates = this.rules
      .filter((r) => r.enabled)
      .filter((r) => {
        const conds = r.conditions.filter((c) => c.required !== false)
        if (!conds.some((c) => c.type === type && this.matchFilters(c, event, ctx))) return false
        // 可选条件组：任一命中即可（无可选条件时视为满足）
        const optional = r.conditions.filter((c) => c.required === false)
        if (optional.length && !optional.some((c) => c.type === type && this.matchFilters(c, event, ctx))) return false
        return now - (this.cooldowns[r.id] ?? -Infinity) >= (r.cooldownMs || 0)
      })
      .sort((a, b) => (b.priority || 0) - (a.priority || 0))

    // 鼠标移动条件带持续时间的规则由 update 里的状态机处理，不在事件里触发
    for (const rule of candidates) {
      if (rule.conditions.some((c) => c.type === type && c.sustainMs)) continue
      this.fire(rule, event)
      if (rule.stopOnMatch !== false) break
    }
  }

  fire(rule, event) {
    this.cooldowns[rule.id] = performance.now()
    this.ruleHistory.unshift({ name: rule.name, action: (rule.actions[0] || {}).type, at: Date.now() })
    if (this.ruleHistory.length > 8) this.ruleHistory.length = 8
    this.hooks.onRule?.(rule, event)

    const actions = rule.strategy === 'random'
      ? [pick(rule.actions)]
      : rule.actions
    this.runActions(actions || [], event)
  }

  /* ---------------- 动作系统 ---------------- */

  runActions(actions, event) {
    for (const action of actions) {
      if (!action) continue
      switch (action.type) {
        case 'playAnimation':
          this.play(action.animation, !!action.interrupt)
          break
        case 'randomAnimation':
          this.play(pick(action.pool), !!action.interrupt)
          break
        case 'showMessage':
          this.hooks.onMessage?.(action.text, action.durationMs ?? 1800)
          break
        case 'randomMessage': {
          const list = Array.isArray(action.pool) ? action.pool : (this.messages[action.pool] || [])
          this.hooks.onMessage?.(pick(list), action.durationMs ?? 1800)
          break
        }
        case 'openPanel':
          this.hooks.onPanel?.()
          break
        case 'pomodoro':
          if (action.command === 'start') {
            this.pomodoro = { remaining: action.durationMs ?? 30000, label: action.label ?? '专注' }
            this.hooks.onPomodoro?.('start', this.pomodoro)
          } else {
            this.pomodoro = null
            this.hooks.onPomodoro?.('stop', null)
          }
          break
        case 'movePet':
          this.hooks.onMove?.(action.direction, action.speed ?? 120, action.durationMs ?? 1200, action.easing ?? 'easeInOut')
          break
        case 'roam':
          this.hooks.onRoam?.()
          break
        case 'changeScale':
          this.hooks.onScale?.(action.delta ?? 0.1)
          break
        case 'changeOpacity':
          this.hooks.onOpacity?.(action.delta ?? -0.1)
          break
        case 'hidePet':
          this.hooks.onVisible?.(false)
          break
        case 'showPet':
          this.hooks.onVisible?.(true)
          break
        case 'resetPosition':
          this.hooks.onReset?.()
          break
        case 'delay':
          // 网页里延时用一次性定时器，动作序列不阻塞
          if (action.ms > 0 && action.then) setTimeout(() => this.runActions([action.then], event), action.ms)
          break
        case 'noop':
        default:
          break
      }
    }
  }

  /* ---------------- 状态型规则 ---------------- */

  liveCondition(cond, ctx, now) {
    if (!cond) return false
    const type = cond.type
    if (type === 'mouseMove' || type === 'mouseEnter' || type === 'mouseLeave') {
      const dist = ctx.distanceToPetCenter ?? Infinity
      for (const f of cond.filters || []) {
        if (f.field === 'distanceToPetCenter' && !cmp(dist, f.operator, f.value)) return false
      }
      return true
    }
    if (type === 'mouseStill') {
      const still = now - (ctx.lastMouseMoveAt || now)
      for (const f of cond.filters || []) {
        if (f.field === 'stillDurationMs' && !cmp(still, f.operator, f.value)) return false
      }
      return true
    }
    return false
  }

  updateStates(dt, ctx) {
    const now = performance.now()
    for (const rule of this.rules) {
      if (!rule.enabled || !rule.state) continue
      const enter = rule.conditions.find((c) => c.sustainMs)
      if (!enter) continue

      const active = this.activeStates.has(rule.id)
      const ok = !active && this.liveCondition(enter, ctx, now)
      this.sustain[rule.id] = ok ? (this.sustain[rule.id] || 0) + dt * 1000 : 0

      if (!active && this.sustain[rule.id] >= enter.sustainMs) {
        this.activeStates.set(rule.id, { enteredAt: now })
        this.fire(rule, { type: enter.type })
        continue
      }
      if (!active) continue

      let exitHit = false
      for (let i = 0; i < (rule.state.exitConditions || []).length; i += 1) {
        const ec = rule.state.exitConditions[i]
        const key = `${rule.id}:${i}`
        const hit = this.liveCondition(ec, ctx, now)
        this.exitSustain[key] = hit ? (this.exitSustain[key] || 0) + dt * 1000 : 0
        if (this.exitSustain[key] >= (ec.sustainMs || 0)) exitHit = true
      }
      if (exitHit) {
        this.activeStates.delete(rule.id)
        this.sustain[rule.id] = 0
        this.runActions(rule.state.exitActions || [], {})
      }
    }
  }

  updateKeyframe(ctx) {
    if (this.activeStates.size === 0 || !this.keyframe || !ctx.mouse || !ctx.pet) {
      if (this.keyframe) {
        this.keyframe = null
        this.hooks.onKeyframe?.(null, 0)
      }
      return
    }
    const dx = ctx.mouse.x - ctx.pet.x
    const dy = ctx.mouse.y - ctx.pet.y
    // 手册映射：上 0 / 右 0.25 / 下 0.5 / 左 0.75
    let angle = Math.atan2(dy, dx)
    let progress = ((angle + Math.PI / 2) / (2 * Math.PI) + 1) % 1
    const anim = this.animations[this.keyframe.anim]
    const frame = anim ? Math.min(anim.count - 1, Math.floor(progress * anim.count)) : 0
    this.keyframe.progress = progress
    this.hooks.onKeyframe?.(this.keyframe.anim, frame, dx >= 0 ? 1 : -1)
  }

  /* ---------------- 主循环 ---------------- */

  update(dt, ctx) {
    if (!this.enabled) return
    const now = performance.now()

    if (now >= this.nextRandomTimerAt) {
      this.emit('randomTimer', {}, ctx)
      this.nextRandomTimerAt = this.scheduleRandomTimer()
    }

    const stillMs = now - this.lastMouseMoveAt
    if (stillMs > 20000 && !this.idleFired) {
      this.emit('idle', { idleMs: stillMs }, ctx)
      this.idleFired = true
    }
    if (stillMs < 3000) this.idleFired = false

    if (stillMs > 6000 && !this.stillFired) {
      this.emit('mouseStill', { stillDurationMs: stillMs }, ctx)
      this.stillFired = true
    }
    if (stillMs < 2000) this.stillFired = false

    this.updateStates(dt, ctx)
    this.updateKeyframe(ctx)
    this.advanceAnim(dt)

    if (this.pomodoro) {
      this.pomodoro.remaining -= dt * 1000
      if (this.pomodoro.remaining <= 0) {
        const label = this.pomodoro.label
        this.pomodoro = null
        this.hooks.onPomodoro?.('stop', null)
        this.emit('pomodoroComplete', { label }, ctx)
      }
    }
  }

  noteMouseMove() {
    this.lastMouseMoveAt = performance.now()
  }

  /* ---------------- 调试面板数据 ---------------- */

  exportRules() {
    return JSON.stringify({ type: 'playway.pet.rules', schemaVersion: 1, rules: this.rules }, null, 2)
  }

  importRules(json) {
    try {
      const data = typeof json === 'string' ? JSON.parse(json) : json
      if (!Array.isArray(data.rules)) return false
      this.rules = data.rules
      this.cooldowns = Object.create(null)
      return true
    } catch {
      return false
    }
  }

  toggleRule(id) {
    const rule = this.rules.find((r) => r.id === id)
    if (!rule) return
    rule.enabled = !rule.enabled
  }

  snapshot() {
    return {
      anim: this.currentAnim,
      pending: this.pendingAnim,
      keyframe: this.keyframe?.anim || null,
      pomodoro: this.pomodoro,
      activeStates: [...this.activeStates.keys()],
      events: this.eventHistory.slice(0, 8),
      rules: this.ruleHistory.slice(0, 6),
      allRules: this.rules.map((r) => ({ id: r.id, name: r.name, enabled: r.enabled, priority: r.priority || 0 })),
    }
  }
}
