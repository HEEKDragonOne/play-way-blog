/**
 * 风控 / 看门狗行为监测
 *
 * 职责：
 * - 维护威胁等级 threatLevel(0 平静 / 1 警戒 / 2 生气 / 3 攻击)
 * - 等级随时间自动衰减回平静
 * - 内置前端行为检测：切标签页、复制/剪切、高频点击、开发者工具
 * - 暴露 window.playwayPet 供后端风控或业务代码注入事件
 *
 * 设计上不直接依赖 Vue / 引擎：通过 onThreat 回调把等级变化交给上层，
 * 由上层调用引擎 emit('threat')，保持规则引擎是唯一的动画调度入口。
 */

/** 离线兜底参数；运行时由后台 pet_config.security 覆盖 */
const DEFAULT_SECURITY_CONFIG = {
  behaviorDetection: true,
  decayMs: { 1: 9000, 2: 11000, 3: 7000 },
  thresholds: {
    tabSwitchesForAngry: 4,
    copyEventsForAngry: 5,
    rapidClickCount: 9,
    devtoolsEnabled: true,
  },
}

function normalizeConfig(config) {
  const value = config || {}
  return {
    behaviorDetection: value.behaviorDetection !== false,
    decayMs: { ...DEFAULT_SECURITY_CONFIG.decayMs, ...(value.decayMs || {}) },
    thresholds: { ...DEFAULT_SECURITY_CONFIG.thresholds, ...(value.thresholds || {}) },
  }
}

export class PetSecurity {
  constructor(hooks = {}) {
    this.hooks = hooks
    this.config = normalizeConfig(hooks.config)
    this.level = 0
    this.type = 'none'
    this.detail = ''
    this.decayTimer = 0
    this.lastThreatAt = 0
    this.enabled = true

    // 行为检测计数
    this.tabSwitches = 0
    this.copyEvents = 0
    this.clickTimes = []
    this.devtoolsOpen = false
    this.handlers = []
    // DevTools 停靠打开时浏览器外框(outer)不变、页面可视区(inner)变小，
    // 因此以「外框 - 可视区」的初始差值为基准，观察该差值的增量。
    this.baseChrome = {
      w: window.outerWidth - window.innerWidth,
      h: window.outerHeight - window.innerHeight,
    }
  }

  /** 注入威胁。level: 0-3；type: 业务类型；detail: 说明；force: 内部降级用 */
  report(type, level = 1, detail = '', force = false) {
    if (!this.enabled) return this.snapshot()
    const lv = Math.max(0, Math.min(3, Number(level) || 0))
    // 同级或更低时不重置冷却时间，避免高频上报刷屏；内部衰减除外
    if (lv < this.level && !force) return this.snapshot()

    this.level = lv
    this.type = type || (lv ? 'manual' : 'none')
    this.detail = String(detail || '')
    this.lastThreatAt = Date.now()
    this.hooks.onThreat?.(this.snapshot())
    this.scheduleDecay()
    return this.snapshot()
  }

  /** 快捷方法 */
  alert(detail) { return this.report('alert', 1, detail) }
  angry(detail) { return this.report('angry', 2, detail) }
  attack(detail) { return this.report('attack', 3, detail) }
  calm() {
    this.clearDecay()
    this.level = 0
    this.type = 'calm'
    this.detail = ''
    this.hooks.onThreat?.(this.snapshot())
    return this.snapshot()
  }

  /** 后台风控参数热更新 */
  updateConfig(config) {
    this.config = normalizeConfig(config)
    if (this.level > 0) this.scheduleDecay()
  }

  scheduleDecay() {
    this.clearDecay()
    if (this.level <= 0) return
    const delay = this.config.decayMs[this.level] || 8000
    this.decayTimer = window.setTimeout(() => {
      if (this.level > 0) this.report('decay', this.level - 1, '情绪平复', true)
    }, delay)
  }

  clearDecay() {
    if (this.decayTimer) {
      clearTimeout(this.decayTimer)
      this.decayTimer = 0
    }
  }

  snapshot() {
    return {
      level: this.level,
      type: this.type,
      detail: this.detail,
      at: this.lastThreatAt,
    }
  }

  setEnabled(v) {
    this.enabled = !!v
    if (!this.enabled) this.calm()
  }

  /* ---------------- 内置前端行为检测 ---------------- */

  listen(target, type, fn, opts) {
    target.addEventListener(type, fn, opts)
    this.handlers.push(() => target.removeEventListener(type, fn, opts))
  }

  install() {
    // 1) 切换标签页：离开页面视为可疑，频繁切换升级为生气
    this.listen(document, 'visibilitychange', () => {
      if (!this.config.behaviorDetection) return
      if (document.hidden) {
        this.tabSwitches += 1
        const lv = this.tabSwitches >= this.config.thresholds.tabSwitchesForAngry ? 2 : 1
        this.report('visibilitychange', lv, `离开页面 ${this.tabSwitches} 次`)
      } else {
        // 回到页面一段时间后恢复计数
        window.setTimeout(() => { this.tabSwitches = Math.max(0, this.tabSwitches - 1) }, 12000)
      }
    })

    // 2) 复制 / 剪切：短时间多次视为批量抓取内容
    const onCopy = () => {
      if (!this.config.behaviorDetection) return
      this.copyEvents += 1
      const lv = this.copyEvents >= this.config.thresholds.copyEventsForAngry ? 2 : 1
      this.report('copy', lv, `复制 ${this.copyEvents} 次`)
      window.setTimeout(() => { this.copyEvents = Math.max(0, this.copyEvents - 1) }, 15000)
    }
    this.listen(document, 'copy', onCopy)
    this.listen(document, 'cut', onCopy)

    // 3) 高频点击：1 秒内超过 8 次视为异常连点
    this.listen(document, 'pointerdown', (e) => {
      if (!this.config.behaviorDetection || e.button !== 0) return
      const now = Date.now()
      this.clickTimes.push(now)
      this.clickTimes = this.clickTimes.filter((t) => now - t < 1000)
      if (this.clickTimes.length >= this.config.thresholds.rapidClickCount) {
        this.report('rapidClick', 2, `1 秒内 ${this.clickTimes.length} 次点击`)
        this.clickTimes = []
      }
    })

    // 4) 开发者工具：观察「外框 - 可视区」差值的增量。
    //    DevTools 停靠后占用页面区域，innerWidth/Height 缩小而 outer 不变，
    //    差值会突然增大（侧边停靠约 +360，底部停靠约 +250）。
    //    注意：独立窗口(undocked)打开 DevTools 时窗口尺寸不变，此粗略方法无法识别。
    const checkDevtools = () => {
      if (!this.config.behaviorDetection || !this.config.thresholds.devtoolsEnabled) return
      const chromeW = window.outerWidth - window.innerWidth
      const chromeH = window.outerHeight - window.innerHeight
      const dw = chromeW - this.baseChrome.w
      const dh = chromeH - this.baseChrome.h
      const opened = dw > 160 || dh > 160
      if (opened !== this.devtoolsOpen) {
        this.devtoolsOpen = opened
        if (opened) this.report('devtools', 3, '检测到开发者工具')
      }
      // 未打开时刷新基准，兼容浏览器工具栏、缩放等正常变化
      if (!opened) this.baseChrome = { w: chromeW, h: chromeH }
    }
    this.listen(window, 'resize', checkDevtools)
    // 定时补检：部分场景 resize 不触发（如 DevTools 在页面加载后停靠且未改变窗口外框）
    this.devtoolsPoll = window.setInterval(checkDevtools, 1500)
  }

  destroy() {
    this.clearDecay()
    if (this.devtoolsPoll) window.clearInterval(this.devtoolsPoll)
    this.handlers.forEach((off) => off())
    this.handlers = []
  }
}

/** 暴露全局 API，供后端风控推送或业务代码调用 */
export function exposeGlobalApi(security) {
  const api = {
    report: (type, level, detail) => security.report(type, level, detail),
    reportEvent: (payload = {}) => security.report(payload.type || 'external', payload.level ?? 1, payload.detail || ''),
    alert: (detail) => security.alert(detail),
    angry: (detail) => security.angry(detail),
    attack: (detail) => security.attack(detail),
    calm: () => security.calm(),
    getState: () => security.snapshot(),
    setEnabled: (v) => security.setEnabled(v),
  }
  window.playwayPet = api
  return api
}
