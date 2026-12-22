<script setup>
/** 像素桌宠柯基组件：由规则引擎驱动的动画与情绪交互 */
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { ANIMATIONS, SHEET, CELL, DEFAULT_ROAMING, mergePetConfig } from '@/pet/config'
import { PetEngine } from '@/pet/engine'
import { PetSecurity, exposeGlobalApi } from '@/pet/security'

/** 展示开关由 App.vue 判断；这里接收后台下发的完整运行配置 */
const props = defineProps({
  config: { type: Object, default: null },
})

/** 首帧配置：接口已返回才挂载本组件，此处一定有后台配置 */
const initialConfig = mergePetConfig(props.config)

const spriteEl = ref(null)
const shadowEl = ref(null)
const speechEl = ref(null)
const fxEl = ref(null)
const scaleRef = ref(initialConfig.display.scale)
const opacityRef = ref(initialConfig.display.opacity)

const engine = shallowRef(null)
const security = shallowRef(null)
const threatInfo = ref({ level: 0, type: 'none', detail: '' })
const fx = ref('') // 当前特效类：alert / angry / attack
const crackVisible = ref(false)
const crackOrigin = ref({ x: 50, y: 50 })
const crackPaths = ref([])
const crackShards = ref([])
let fxTimer = 0
let crackTimer = 0
let attackDash = null // { phase, t, fromX, fromY, toX, toY }

/* ---------------- 运行时状态 ---------------- */
const dog = {
  x: 0,
  y: 0,
  vx: 0,
  vy: 0,
  dragOffsetX: 0,
  dragOffsetY: 0,
  downX: 0,
  downY: 0,
  downAt: 0,
  lastMoveX: 0,
  lastMoveY: 0,
  lastMoveT: 0,
  dragging: false,
  airborne: false,
  landY: 0,
  squash: 0,
  facing: 1,
  scale: initialConfig.display.scale,
  opacity: initialConfig.display.opacity,
  visible: true,
  keyAnim: null,
  keyFrame: 0,
}

const mouse = { x: -9999, y: -9999, seen: false }
let moveTask = null // { dirX, dirY, speed, remaining, easing, elapsed }
let roamTarget = null
/** 持续漫游状态：idle 走向目标 / pause 到站停顿 / 互动时暂停 */
const roam = {
  ...DEFAULT_ROAMING,
  pauseUntil: 0,        // 到站停顿结束时刻（performance.now 毫秒）
  interactUntil: 0,     // 互动锁定结束时刻，期间不散步
  actionArmed: false,   // 本次停顿是否还应触发说话/挥手
}
let walkAnim = null // 当前锁定的跑动画（跟随朝向切换），null 表示未在行走
let displayW = CELL.w * dog.scale
let displayH = CELL.h * dog.scale
let vw = window.innerWidth
let vh = window.innerHeight
let rafId = 0
let lastTs = 0
let speechTimer = 0
let lastPaint = ''
let lastClickAt = 0

function rand(a, b) {
  return a + Math.random() * (b - a)
}
function clamp(v, a, b) {
  return Math.max(a, Math.min(b, v))
}

function bounds() {
  return {
    minX: displayW * 0.42,
    maxX: vw - displayW * 0.42,
    minY: Math.min(displayH * 0.9, vh * 0.28),
    maxY: vh - 10,
  }
}

function applySheetSize() {
  const el = spriteEl.value
  if (!el) return
  el.style.width = `${displayW}px`
  el.style.height = `${displayH}px`
  // 情绪动画用独立图，尺寸变化时让其重绘切回正确图源
  const anim = ANIMATIONS[engine.value?.currentAnim]
  if (!anim?.sprite) {
    el.style.backgroundImage = `url(${SHEET})`
    el.style.backgroundSize = `${CELL.w * CELL.cols * dog.scale}px ${CELL.h * CELL.rows * dog.scale}px`
  } else {
    el.style.backgroundSize = '100% 100%'
  }
  el.style.opacity = String(dog.opacity)
  lastPaint = '' // 强制下一帧按新 scale 重算 backgroundPosition
}

function resize() {
  vw = window.innerWidth
  vh = window.innerHeight
  dog.scale = scaleRef.value
  displayW = CELL.w * dog.scale
  displayH = CELL.h * dog.scale
  dog.x = clamp(dog.x, displayW * 0.4, vw - displayW * 0.4)
  dog.y = clamp(dog.y, displayH * 0.6, vh - 12)
  applySheetSize()
}

function showMessage(text, durationMs = 1800) {
  const el = speechEl.value
  if (!el || !text) return
  el.textContent = text
  el.style.opacity = '1'
  speechTimer = durationMs / 1000
}

/* ---------------- 风控回调 ---------------- */
function onThreat(state) {
  threatInfo.value = state
  fx.value = state.level >= 3 ? 'attack' : state.level >= 2 ? 'angry' : state.level >= 1 ? 'alert' : ''
  clearTimeout(fxTimer)
  // 特效层比情绪本身略短，避免表情已恢复还挂着红光
  if (fx.value) {
    const ms = state.level >= 3 ? 2600 : state.level >= 2 ? 2600 : 1800
    fxTimer = window.setTimeout(() => { fx.value = '' }, ms)
  }
  // 情绪归零时主动恢复默认待机（愤怒是 hold 动画，规则不会自动切走）
  if (state.level === 0) engine.value?.play('idle', true)
  // 情绪等级作为事件交给规则引擎，由规则决定播什么动画/说什么话
  engine.value?.emit('threat', { threatLevel: state.level, threatType: state.type, detail: state.detail }, ctx())
  // 攻击等级：先冲向目标撞屏，撞击瞬间由 updateAttackDash 触发裂屏
  if (state.level >= 3 && state.type !== 'decay' && state.type !== 'calm') startAttackDash()
}

/** 生成从撞击点放射的裂纹路径 + 飞散碎片 */
function buildCracks(cxPct, cyPct) {
  const cracks = []
  const cx = cxPct
  const cy = cyPct
  const rays = 11
  for (let i = 0; i < rays; i += 1) {
    const a = (i / rays) * Math.PI * 2 + rand(-0.18, 0.18)
    let x = cx
    let y = cy
    let d = `M ${x.toFixed(1)} ${y.toFixed(1)}`
    const segs = 3 + Math.floor(Math.random() * 2)
    const total = rand(26, 60)
    for (let s = 0; s < segs; s += 1) {
      const step = (total / segs) * rand(0.7, 1.3)
      const jitter = rand(-0.28, 0.28)
      x += Math.cos(a + jitter) * step
      y += Math.sin(a + jitter) * step * 0.62 // 屏幕比例压扁
      d += ` L ${x.toFixed(1)} ${y.toFixed(1)}`
      // 分叉
      if (Math.random() < 0.45) {
        const ba = a + rand(-0.9, 0.9)
        const bl = step * rand(0.5, 1)
        d += ` M ${x.toFixed(1)} ${y.toFixed(1)} L ${(x + Math.cos(ba) * bl).toFixed(1)} ${(y + Math.sin(ba) * bl * 0.62).toFixed(1)}`
        d += ` M ${x.toFixed(1)} ${y.toFixed(1)}`
      }
    }
    cracks.push({ d, delay: rand(0, 0.12) })
  }
  // 环状裂纹（蛛网）
  for (let ring = 1; ring <= 2; ring += 1) {
    const r = ring * 14 + rand(-2, 2)
    const pts = []
    for (let i = 0; i < rays; i += 1) {
      const a = (i / rays) * Math.PI * 2
      pts.push(`${(cx + Math.cos(a) * r).toFixed(1)},${(cy + Math.sin(a) * r * 0.62).toFixed(1)}`)
    }
    cracks.push({ d: `M ${pts.join(' L ')} Z`, delay: 0.1 + ring * 0.07, ring: true })
  }
  crackPaths.value = cracks

  const shards = []
  for (let i = 0; i < 14; i += 1) {
    shards.push({
      x: cxPct, y: cyPct,
      dx: rand(-42, 42), dy: rand(-38, 30),
      rot: rand(-180, 180),
      size: rand(4, 13),
      delay: rand(0.02, 0.2),
    })
  }
  crackShards.value = shards
}

function startAttackDash() {
  const b = bounds()
  // 从小狗当前位置扑击：保留短促瞬移手感，但绝不飞到鼠标/面板所在的角落
  const homeX = dog.x
  const homeY = dog.y
  const dirX = mouse.seen && Math.abs(mouse.x - homeX) > 6 ? (mouse.x >= homeX ? 1 : -1) : dog.facing
  const dashLen = clamp((mouse.seen ? Math.abs(mouse.x - homeX) : 80) * 0.35, 46, 88)
  const tx = clamp(homeX + dirX * dashLen, b.minX, b.maxX)
  const ty = clamp(homeY - 10, b.minY, b.maxY)
  attackDash = {
    phase: 'charge', t: 0,
    fromX: homeX, fromY: homeY,
    toX: tx, toY: ty,
    homeX, homeY,
  }
  roamTarget = null
  moveTask = null
  walkAnim = null
  dog.facing = dirX
}

function impactScreen() {
  // 撞击点 = 小狗此刻实际所在的屏幕位置（取身体中心），狗在哪儿就撞哪儿
  const px = (dog.x / vw) * 100
  const py = ((dog.y - displayH * 0.5) / vh) * 100
  crackOrigin.value = { x: clamp(px, 0, 100), y: clamp(py, 0, 100) }
  buildCracks(crackOrigin.value.x, crackOrigin.value.y)
  crackVisible.value = true
  clearTimeout(crackTimer)
  crackTimer = window.setTimeout(() => { crackVisible.value = false }, 1600)
}

function updateAttackDash(dt) {
  if (!attackDash) return
  const d = attackDash
  d.t += dt
  if (d.phase === 'charge') {
    dog.squash = Math.min(0.12, d.t * 0.4)
    if (d.t >= 0.22) { d.phase = 'dash'; d.t = 0; dog.squash = 0 }
    return
  }
  if (d.phase === 'dash') {
    const p = clamp(d.t / 0.2, 0, 1)
    const e = p * p // 加速冲刺
    dog.x = d.fromX + (d.toX - d.fromX) * e
    dog.y = d.fromY + (d.toY - d.fromY) * e
    engine.value?.play(dog.facing > 0 ? 'runRight' : 'runLeft', true)
    if (p >= 1) {
      d.phase = 'recover'
      d.t = 0
      impactScreen()
      engine.value?.play('attack', true)
      dog.squash = 0.2
    }
    return
  }
  if (d.phase === 'recover') {
    // 撞完弹回原来的站立点，而不是停在右下角
    const p = clamp(d.t / 0.55, 0, 1)
    const k = ease(p, 'easeOut')
    dog.x = d.toX + (d.homeX - d.toX) * k
    dog.y = d.toY + (d.homeY - d.toY) * k + Math.sin(p * Math.PI) * 6
    if (p >= 1) {
      const b = bounds()
      dog.x = clamp(d.homeX, b.minX, b.maxX)
      dog.y = clamp(d.homeY, b.minY, b.maxY)
      attackDash = null
    }
  }
}

function createSecurity() {
  const s = new PetSecurity({ onThreat, config: initialConfig.security })
  s.install()
  exposeGlobalApi(s)
  security.value = s
  return s
}

/* ---------------- 引擎回调 ---------------- */
function createEngine() {
  const e = new PetEngine(initialConfig, {
    onAnimation: (name) => {
      lastPaint = ''
      // 外部动画（点击/拖拽/追踪等）打断行走时，让狗站定把动作演完，而不是继续滑行
      if (name !== 'runLeft' && name !== 'runRight' && walkAnim) {
        walkAnim = null
        roamTarget = null
        moveTask = null
      }
    },
    onKeyframe: (anim, frame, facing) => {
      dog.keyAnim = anim
      dog.keyFrame = frame
      if (facing) dog.facing = facing
      lastPaint = ''
    },
    onMessage: (text, ms) => showMessage(text, ms),
    onPanel: () => {},
    onPomodoro: (cmd, state) => {
      if (cmd === 'start') showMessage(`${state.label}开始啦，${Math.round(state.remaining / 1000)} 秒后见`, 2000)
    },
    onMove: (direction, speed, durationMs, easing) => {
      const map = {
        up: [0, -1], down: [0, 1], left: [-1, 0], right: [1, 0],
        'left-up': [-1, -1], 'right-up': [1, -1], 'left-down': [-1, 1], 'right-down': [1, 1],
      }
      const [dx, dy] = map[direction] || [0, 0]
      moveTask = { dirX: dx, dirY: dy, speed, remaining: durationMs / 1000, elapsed: 0, easing }
    },
    onRoam: () => {
      // 规则引擎触发的一次性散步（后台自定义规则仍可用），交状态机统一驱动
      roamTarget = pickRoamTarget()
      roam.pauseUntil = 0
    },
    onScale: (delta) => setScale(scaleRef.value + delta),
    onOpacity: (delta) => {
      opacityRef.value = clamp(+(opacityRef.value + delta).toFixed(2), 0.4, 1)
      dog.opacity = opacityRef.value
      applySheetSize()
    },
    onVisible: (v) => {
      dog.visible = v
      if (spriteEl.value) spriteEl.value.style.visibility = v ? 'visible' : 'hidden'
      if (shadowEl.value) shadowEl.value.style.visibility = v ? 'visible' : 'hidden'
    },
    onReset: () => {
      const b = bounds()
      dog.x = (b.minX + b.maxX) / 2
      dog.y = vh * 0.7
      dog.vx = 0
      dog.vy = 0
    },
    onEvent: () => {},
    onRule: () => {},
  })
  engine.value = e
  return e
}

function setScale(v) {
  scaleRef.value = clamp(+Number(v).toFixed(2), 0.5, 1.6)
  dog.scale = scaleRef.value
  resize()
}

/* ---------------- 事件采集 ---------------- */
function ctx() {
  return {
    pet: { x: dog.x, y: dog.y },
    mouse: { x: mouse.x, y: mouse.y },
    lastMouseMoveAt: engine.value?.lastMouseMoveAt,
    distanceToPetCenter: mouse.seen ? Math.hypot(mouse.x - dog.x, mouse.y - dog.y) : Infinity,
  }
}

function emit(type, payload = {}) {
  engine.value?.emit(type, payload, ctx())
}

/** 用户互动：暂停散步，把舞台让给交互动画，冷却结束后自动恢复 */
function markInteraction() {
  roam.interactUntil = performance.now() + roam.interactionCooldownMs
  roamTarget = null
  stopWalking()
}

function onPointerDown(e) {
  if (e.button === 2) {
    markInteraction()
    emit('rightClick', { insidePet: true })
    return
  }
  if (e.button !== 0) return
  markInteraction()
  dog.dragging = true
  dog.downX = e.clientX
  dog.downY = e.clientY
  dog.downAt = performance.now()
  dog.dragOffsetX = e.clientX - dog.x
  dog.dragOffsetY = e.clientY - dog.y
  dog.lastMoveX = e.clientX
  dog.lastMoveY = e.clientY
  dog.lastMoveT = performance.now()
  dog.vx = 0
  dog.vy = 0
  dog.airborne = false
  dog.squash = 0.05
  spriteEl.value?.setPointerCapture?.(e.pointerId)
  emit('dragStart', { insidePet: true })
  e.preventDefault()
}

function onPointerMove(e) {
  if (!dog.dragging) return
  const now = performance.now()
  const dt = Math.max((now - dog.lastMoveT) / 1000, 0.016)
  dog.x = clamp(e.clientX - dog.dragOffsetX, 0, vw)
  dog.y = clamp(e.clientY - dog.dragOffsetY, 0, vh - 6)
  dog.vx = clamp((e.clientX - dog.lastMoveX) / dt, -900, 900)
  dog.vy = clamp((e.clientY - dog.lastMoveY) / dt, -900, 900)
  dog.lastMoveX = e.clientX
  dog.lastMoveY = e.clientY
  dog.lastMoveT = now
}

function onPointerUp(e) {
  if (!dog.dragging) return
  dog.dragging = false
  spriteEl.value?.releasePointerCapture?.(e.pointerId)
  const moved = Math.hypot(e.clientX - dog.downX, e.clientY - dog.downY)
  const held = performance.now() - dog.downAt

  if (moved < 6 && held < 350) {
    if (performance.now() - lastClickAt < 320) {
      emit('dblclick', { insidePet: true })
      lastClickAt = 0
    } else {
      emit('click', { insidePet: true })
      lastClickAt = performance.now()
    }
    return
  }

  const b = bounds()
  dog.x = clamp(dog.x, b.minX, b.maxX)
  dog.landY = clamp(dog.y + rand(40, 160), b.minY, b.maxY)
  dog.airborne = true
  emit('dragEnd', { dragDistance: moved })
}

function onDocumentPointerMove(e) {
  const wasSeen = mouse.seen
  const distBefore = wasSeen ? Math.hypot(mouse.x - dog.x, mouse.y - dog.y) : Infinity
  mouse.x = e.clientX
  mouse.y = e.clientY
  mouse.seen = true
  engine.value?.noteMouseMove()

  if (!wasSeen) emit('mouseEnter', { insidePet: false })
  if (!dog.dragging) {
    const dist = Math.hypot(e.clientX - dog.x, e.clientY - dog.y)
    emit('mouseMove', { distanceToPetCenter: dist, prevDistance: distBefore })
    // 鼠标在宠物附近持续移动 = 用户在关注/互动，续期暂停（停住不动则冷却后自动恢复散步）
    if (dist < roam.interactionRadius) {
      roam.interactUntil = performance.now() + roam.interactionCooldownMs
    }
  }
}

function onContextMenu(e) {
  e.preventDefault()
}

/* ---------------- 物理与动画 ---------------- */
function ease(t, kind) {
  if (kind === 'easeIn') return t * t
  if (kind === 'easeOut') return 1 - (1 - t) * (1 - t)
  if (kind === 'easeInOut') return t * t * (3 - 2 * t)
  return t
}

/** 位移期间的跑动动画：用素材原生左/右朝向帧，按朝向切换；不镜像 */
function setWalking(facing) {
  if (dog.dragging || dog.airborne) return
  if (threatInfo.value.level > 0) return // 情绪态优先，不被走路动画覆盖
  const want = facing >= 0 ? 'runRight' : 'runLeft'
  if (walkAnim === want) return
  walkAnim = want
  engine.value?.play(want, true)
}
function stopWalking() {
  if (!walkAnim) return
  walkAnim = null
  engine.value?.play('idle', true)
}

function updateMoveTask(dt) {
  if (!moveTask || dog.dragging || dog.airborne) return
  moveTask.elapsed += dt
  const startDelay = 0.08
  const endDelay = 0.08
  const total = moveTask.remaining
  if (moveTask.elapsed < startDelay) return
  const span = Math.max(total - startDelay - endDelay, 0.001)
  const p = clamp((moveTask.elapsed - startDelay) / span, 0, 1)
  const prev = clamp((moveTask.elapsed - dt - startDelay) / span, 0, 1)
  const step = (ease(p, moveTask.easing) - ease(prev, moveTask.easing)) * moveTask.speed * total
  dog.x += moveTask.dirX * step
  dog.y += moveTask.dirY * step
  if (moveTask.dirX) dog.facing = moveTask.dirX > 0 ? 1 : -1
  if (moveTask.elapsed >= total) {
    moveTask = null
    stopWalking()
    return
  }
  setWalking(dog.facing)
}

/** 选一个新的散步目标：避开当前位置，落在页面可见区中下部 */
function pickRoamTarget() {
  const b = bounds()
  for (let i = 0; i < 5; i += 1) {
    const x = rand(b.minX, b.maxX)
    const y = rand(b.minY, b.maxY)
    if (Math.hypot(x - dog.x, y - dog.y) > 160) return { x, y }
  }
  return { x: rand(b.minX, b.maxX), y: rand(b.minY, b.maxY) }
}

/** 到站小动作：偶尔说句话或挥挥手，然后继续待机 */
function roamIdleAction() {
  const e = engine.value
  if (!e) return
  if (Math.random() < 0.5) {
    e.runActions([{ type: 'randomMessage', pool: 'random', durationMs: 1800 }], {})
  } else {
    e.runActions([{ type: 'playAnimation', animation: 'wave', interrupt: true }], {})
  }
}

/**
 * 持续漫游状态机：
 * - 互动锁定中 / 风控情绪 / 拖拽抛掷 / 被打断时：暂停散步
 * - 到站停顿期间：站立待机，可能说句话或挥手
 * - 其余时间：持续走向目标，走到后立刻选下一个目标（几乎一直在动）
 */
function updateRoam(dt) {
  if (!roam.enabled) return
  const now = performance.now()

  // 互动 / 情绪 / 拖拽 期间：暂停散步并让出动画控制权
  if (now < roam.interactUntil || threatInfo.value.level > 0 || dog.dragging || dog.airborne) {
    if (roamTarget || walkAnim) {
      roamTarget = null
      stopWalking()
    }
    return
  }

  // 刚从互动恢复：稍作停留再起步，避免瞬移感和动画抢拍
  if (roam.pauseUntil > now) return

  if (!roamTarget) {
    // 进入停顿：站立待机，并决定是否说句话/挥手（一次停顿只触发一次）
    if (roam.actionArmed) {
      roam.actionArmed = false
      if (Math.random() < roam.actionChance) roamIdleAction()
    }
    roam.pauseUntil = now + rand(roam.pauseMinMs, roam.pauseMaxMs)
    roamTarget = pickRoamTarget()
    return
  }

  const dx = roamTarget.x - dog.x
  const dy = roamTarget.y - dog.y
  const dist = Math.hypot(dx, dy)
  if (dist < 14) {
    roamTarget = null
    roam.actionArmed = true
    stopWalking()
    return
  }
  dog.x += (dx / dist) * roam.speed * dt
  dog.y += (dy / dist) * roam.speed * dt * 0.45
  dog.facing = dx >= 0 ? 1 : -1
  setWalking(dog.facing)
}

function updatePhysics(dt) {
  if (attackDash) { updateAttackDash(dt); return }
  if (dog.dragging) return
  if (dog.airborne) {
    dog.vy += 1500 * dt
    dog.x += dog.vx * dt
    dog.y += dog.vy * dt
    const b = bounds()
    dog.x = clamp(dog.x, b.minX, b.maxX)
    if (dog.vy > 0 && dog.y >= dog.landY) {
      dog.y = dog.landY
      dog.airborne = false
      dog.vx = 0
      dog.vy = 0
      dog.squash = 0.18
      engine.value?.play('idle', true)
    }
    return
  }
  updateMoveTask(dt)
  updateRoam(dt)
  if (dog.squash > 0) dog.squash = Math.max(0, dog.squash - dt * 0.7)
}

function render() {
  const el = spriteEl.value
  if (!el) return

  const tx = dog.x - displayW / 2
  const ty = dog.y - displayH * 0.94
  const sy = 1 - (dog.airborne ? -0.05 : dog.squash)
  // 跑动画自带左/右朝向帧（row1 右 / row2 左），不能再镜像；其余动画按朝向翻转
  const running = engine.value?.currentAnim === 'runLeft' || engine.value?.currentAnim === 'runRight'
  const flipX = running ? 1 : dog.facing
  el.style.transform = `translate3d(${tx.toFixed(1)}px, ${ty.toFixed(1)}px, 0) scale(${flipX}, ${sy.toFixed(3)})`

  let animName = engine.value?.currentAnim || 'idle'
  let frame = engine.value
    ? Math.floor((engine.value.animElapsed / 1000) * (ANIMATIONS[animName]?.fps || 6)) % (ANIMATIONS[animName]?.count || 1)
    : 0
  if (dog.keyAnim) {
    animName = dog.keyAnim
    frame = dog.keyFrame
  }

  const paintKey = `${animName}:${frame}`
  if (paintKey !== lastPaint) {
    const anim = ANIMATIONS[animName] || ANIMATIONS.idle
    if (anim.sprite) {
      // 风控情绪动画：独立透明 PNG，铺满单格
      el.style.backgroundImage = `url(${anim.sprite})`
      el.style.backgroundSize = '100% 100%'
      el.style.backgroundPosition = '0 0'
    } else {
      if (el.style.backgroundImage !== `url(${SHEET})`) {
        el.style.backgroundImage = `url(${SHEET})`
        el.style.backgroundSize = `${CELL.w * CELL.cols * dog.scale}px ${CELL.h * CELL.rows * dog.scale}px`
      }
      const px = -(frame % anim.count) * CELL.w * dog.scale
      const py = -anim.row * CELL.h * dog.scale
      el.style.backgroundPosition = `${px.toFixed(1)}px ${py.toFixed(1)}px`
    }
    lastPaint = paintKey
  }

  const shadow = shadowEl.value
  if (shadow) {
    const lift = dog.airborne ? clamp((dog.landY - dog.y) / 180, 0, 0.7) : 0
    const s = 1 - lift * 0.45
    shadow.style.transform = `translate3d(${dog.x.toFixed(1)}px, ${dog.y.toFixed(1)}px, 0) translate(-50%, -50%) scale(${s.toFixed(3)}, ${(s * 0.6).toFixed(3)})`
    shadow.style.opacity = (0.16 - lift * 0.1).toFixed(3)
  }

  const speech = speechEl.value
  if (speech && speech.textContent) {
    speech.style.transform = `translate3d(${dog.x.toFixed(1)}px, ${(dog.y - displayH * 0.8).toFixed(1)}px, 0) translate(-50%, -100%)`
  }

  const fxNode = fxEl.value
  if (fxNode) {
    fxNode.style.transform = `translate3d(${dog.x.toFixed(1)}px, ${(dog.y - displayH * 0.5).toFixed(1)}px, 0) translate(-50%, -50%)`
  }
}

function loop(ts) {
  if (!lastTs) lastTs = ts
  const dt = Math.min((ts - lastTs) / 1000, 0.05)
  lastTs = ts

  updatePhysics(dt)
  engine.value.update(dt, ctx())
  render()

  if (speechTimer > 0) {
    speechTimer -= dt
    if (speechTimer <= 0 && speechEl.value) speechEl.value.style.opacity = '0'
  }

  rafId = requestAnimationFrame(loop)
}

/** 后台配置热更新：显示参数立即生效，规则/台词/风控参数无需重建实例 */
function applyRemoteConfig(remote) {
  const cfg = mergePetConfig(remote)
  const scale = Number(cfg.display?.scale)
  if (Number.isFinite(scale) && scale > 0 && scale !== dog.scale) {
    scaleRef.value = scale
    dog.scale = scale
    resize()
  }
  const opacity = Number(cfg.display?.opacity)
  if (Number.isFinite(opacity) && opacity > 0 && opacity !== dog.opacity) {
    opacityRef.value = opacity
    dog.opacity = opacity
    applySheetSize()
  }
  Object.assign(roam, {
    enabled: cfg.roaming?.enabled !== false,
    speed: Number(cfg.roaming?.speed) || DEFAULT_ROAMING.speed,
    pauseMinMs: Number(cfg.roaming?.pauseMinMs) ?? DEFAULT_ROAMING.pauseMinMs,
    pauseMaxMs: Number(cfg.roaming?.pauseMaxMs) ?? DEFAULT_ROAMING.pauseMaxMs,
    actionChance: Number(cfg.roaming?.actionChance) ?? DEFAULT_ROAMING.actionChance,
    interactionRadius: Number(cfg.roaming?.interactionRadius) ?? DEFAULT_ROAMING.interactionRadius,
    interactionCooldownMs: Number(cfg.roaming?.interactionCooldownMs) ?? DEFAULT_ROAMING.interactionCooldownMs,
  })
  if (roam.enabled) roam.pauseUntil = 0
  else { roamTarget = null; stopWalking() }
  engine.value?.updateConfig(cfg)
  security.value?.updateConfig(cfg.security)
}

watch(() => props.config, applyRemoteConfig, { deep: true })

onMounted(() => {
  createEngine()
  createSecurity()
  applyRemoteConfig(props.config)
  dog.x = rand(140, vw - 140)
  dog.y = clamp(vh * rand(0.55, 0.78), 180, vh - 20)
  dog.facing = Math.random() < 0.5 ? -1 : 1
  resize()
  engine.value.play('idle', true)
  render()
  rafId = requestAnimationFrame(loop)
  window.addEventListener('resize', resize)
  window.addEventListener('pointermove', onDocumentPointerMove, { passive: true })
  window.addEventListener('contextmenu', onContextMenu)
  engine.value.emit('appStart', {}, ctx())
})

onBeforeUnmount(() => {
  cancelAnimationFrame(rafId)
  clearTimeout(fxTimer)
  clearTimeout(crackTimer)
  security.value?.destroy()
  delete window.playwayPet
  window.removeEventListener('resize', resize)
  window.removeEventListener('pointermove', onDocumentPointerMove)
  window.removeEventListener('contextmenu', onContextMenu)
})
</script>

<template>
  <div :class="['pet-dog-root', fx ? `fx-${fx}` : '']">
    <div ref="shadowEl" class="pet-dog-shadow" />

    <div
      ref="spriteEl"
      class="pet-dog-sprite"
      title="左键摸摸 · 双击专注 · 拖拽甩抛"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
    />
    <div ref="speechEl" class="pet-dog-speech" />

    <!-- 攻击撞屏：全屏裂纹 + 碎片 + 白闪 -->
    <div v-if="crackVisible" class="pet-crack-layer" aria-hidden="true">
      <div
        class="pet-crack-flash"
        :style="{ '--impact-x': `${crackOrigin.x}%`, '--impact-y': `${crackOrigin.y}%` }"
      />
      <svg class="pet-crack-svg" viewBox="0 0 100 100" preserveAspectRatio="none">
        <g v-for="(c, i) in crackPaths" :key="i">
          <path :d="c.d" class="crack-shadow" :style="{ animationDelay: `${c.delay}s` }" />
          <path :d="c.d" class="crack-line" :style="{ animationDelay: `${c.delay}s` }" />
        </g>
      </svg>
      <span
        v-for="(s, i) in crackShards"
        :key="`s${i}`"
        class="pet-crack-shard"
        :style="{
          left: `${s.x}%`, top: `${s.y}%`,
          width: `${s.size}px`, height: `${s.size}px`,
          '--dx': `${s.dx}vw`, '--dy': `${s.dy}vh`, '--rot': `${s.rot}deg`,
          animationDelay: `${s.delay}s`,
        }"
      />
    </div>

    <!-- 风控情绪特效层：跟随小狗定位 -->
    <div ref="fxEl" :class="['pet-dog-fx', `fx-${fx}`]">
      <span class="fx-anger-mark">💢</span>
      <span class="fx-anger-mark fx-anger-mark-2">💢</span>
      <span class="fx-alert-mark">!</span>
      <span class="fx-shock-ring" />
      <span class="fx-shock-line fx-sl-1" />
      <span class="fx-shock-line fx-sl-2" />
      <span class="fx-shock-line fx-sl-3" />
    </div>

  </div>
</template>

<style scoped>
.pet-dog-root {
  position: fixed;
  inset: 0;
  z-index: 9998;
  pointer-events: none;
  overflow: hidden;
}
.pet-dog-sprite {
  position: absolute;
  top: 0;
  left: 0;
  background-repeat: no-repeat;
  image-rendering: pixelated;
  image-rendering: crisp-edges;
  will-change: transform, background-position;
  pointer-events: auto;
  cursor: grab;
  touch-action: none;
}
.pet-dog-sprite:active { cursor: grabbing; }
/* 风控情绪：只用可合成的 scale / translate，JS 每帧写的 transform 仍独立生效 */
.pet-dog-root.fx-alert .pet-dog-sprite,
.pet-dog-root.fx-angry .pet-dog-sprite { animation: pet-alert-pulse 0.9s ease-in-out infinite; }
.pet-dog-root.fx-attack .pet-dog-sprite { animation: pet-attack-shake 0.12s linear infinite; }
@keyframes pet-alert-pulse {
  0%, 100% { scale: 1; }
  50% { scale: 1.05; }
}
@keyframes pet-attack-shake {
  0%, 100% { translate: 0 0; }
  25% { translate: -2px 0; }
  75% { translate: 2px 0; }
}

/* ===== 攻击撞屏：全屏破裂特效 ===== */
.pet-crack-layer {
  position: fixed;
  inset: 0;
  z-index: 9997;
  pointer-events: none;
  overflow: hidden;
  will-change: transform;
}
.pet-crack-flash {
  position: absolute; inset: 0;
  background: radial-gradient(circle at var(--impact-x, 50%) var(--impact-y, 50%), rgba(255,255,255,.92), rgba(255,240,220,.55) 14%, rgba(229,62,62,.18) 28%, transparent 42%);
  animation: pet-flash 0.5s ease-out forwards;
}
@keyframes pet-flash {
  0% { opacity: 0; }
  12% { opacity: 1; }
  100% { opacity: 0; }
}
.pet-crack-svg {
  position: absolute; inset: 0;
  width: 100%; height: 100%;
}
.pet-crack-svg path {
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-dasharray: 160;
  stroke-dashoffset: 160;
  animation: pet-crack-draw 0.42s cubic-bezier(.2,.8,.3,1) forwards;
}
.pet-crack-svg .crack-shadow {
  stroke: rgba(0,0,0,.66);
  stroke-width: 0.7;
}
.pet-crack-svg .crack-line {
  stroke: #fff;
  stroke-width: 0.32;
}
@keyframes pet-crack-draw {
  0% { stroke-dashoffset: 160; opacity: 0; }
  20% { opacity: 1; }
  100% { stroke-dashoffset: 0; opacity: 0.85; }
}
/* 碎片飞散 */
.pet-crack-shard {
  position: absolute;
  background: linear-gradient(135deg, rgba(255,255,255,.95), rgba(255,190,150,.7));
  border: 1px solid rgba(0,0,0,.35);
  clip-path: polygon(50% 0, 100% 60%, 62% 100%, 0 70%);
  opacity: 0;
  animation: pet-shard-fly 0.9s ease-out forwards;
}
@keyframes pet-shard-fly {
  0% { transform: translate(-50%,-50%) scale(.4) rotate(0); opacity: 0; }
  15% { opacity: 1; }
  100% { transform: translate(calc(-50% + var(--dx)), calc(-50% + var(--dy))) scale(1) rotate(var(--rot)); opacity: 0; }
}
/* 局部震动：仅裂屏层抖动，避免整页 body 参与合成拖慢 canvas 与飘字 */
.pet-crack-layer { animation: pet-crack-shake 0.5s cubic-bezier(.36,.07,.19,.97); }
@keyframes pet-crack-shake {
  0%, 100% { transform: translate3d(0,0,0); }
  10% { transform: translate3d(-6px, 3px, 0); }
  22% { transform: translate3d(5px, -4px, 0); }
  36% { transform: translate3d(-5px, -3px, 0); }
  50% { transform: translate3d(4px, 3px, 0); }
  66% { transform: translate3d(-3px, 2px, 0); }
  80% { transform: translate3d(2px, -1px, 0); }
}

/* 特效层容器 */
.pet-dog-fx {
  position: absolute; top: 0; left: 0;
  width: 0; height: 0;
  pointer-events: none;
  will-change: transform;
}
.pet-dog-fx .fx-anger-mark,
.pet-dog-fx .fx-alert-mark,
.pet-dog-fx .fx-shock-ring,
.pet-dog-fx .fx-shock-line { display: none; position: absolute; }

/* 生气：头顶两个怒气符号上下浮动 */
.pet-dog-root.fx-angry .fx-anger-mark,
.pet-dog-root.fx-attack .fx-anger-mark {
  display: block;
  font-size: 17px;
  left: -46px; top: -78px;
  animation: pet-anger-float 1.1s ease-in-out infinite;
}
.pet-dog-root.fx-angry .fx-anger-mark-2,
.pet-dog-root.fx-attack .fx-anger-mark-2 {
  left: 30px; top: -88px;
  animation-delay: 0.35s;
}
@keyframes pet-anger-float {
  0%, 100% { transform: translateY(4px) rotate(-8deg); opacity: 0.5; }
  50% { transform: translateY(-6px) rotate(10deg); opacity: 1; }
}

/* 警戒：头顶感叹号闪烁 */
.pet-dog-root.fx-alert .fx-alert-mark {
  display: block;
  left: -6px; top: -82px;
  width: 22px; height: 22px;
  line-height: 22px; text-align: center;
  border-radius: 50%;
  background: #f6ad55; color: #1a202c;
  font-size: 15px; font-weight: 900;
  box-shadow: 0 0 10px rgba(246,173,85,.8);
  animation: pet-alert-blink 0.7s steps(2) infinite;
}
@keyframes pet-alert-blink { 0%,49% { opacity: 1; } 50%,100% { opacity: 0.15; } }

/* 攻击：红色冲击环 + 速度线 */
.pet-dog-root.fx-attack .fx-shock-ring {
  display: block;
  left: -60px; top: -60px;
  width: 120px; height: 120px;
  border: 3px solid rgba(229,62,62,.85);
  border-radius: 50%;
  animation: pet-shock 0.6s ease-out infinite;
}
@keyframes pet-shock {
  0% { transform: scale(.4); opacity: .9; }
  100% { transform: scale(1.3); opacity: 0; }
}
.pet-dog-root.fx-attack .fx-shock-line {
  display: block;
  left: -70px; top: -20px;
  width: 46px; height: 3px;
  background: linear-gradient(90deg, transparent, #e53e3e);
  animation: pet-dash 0.4s linear infinite;
}
.pet-dog-root.fx-attack .fx-sl-2 { top: 6px; left: -84px; width: 60px; animation-delay: .12s; }
.pet-dog-root.fx-attack .fx-sl-3 { top: 32px; left: -66px; animation-delay: .24s; }
@keyframes pet-dash {
  0% { transform: translateX(0); opacity: 0; }
  40% { opacity: 1; }
  100% { transform: translateX(-26px); opacity: 0; }
}
.pet-dog-shadow {
  position: absolute;
  top: 0; left: 0;
  width: 80px; height: 20px;
  border-radius: 50%;
  background: radial-gradient(ellipse, rgba(20, 28, 42, 0.5), rgba(20, 28, 42, 0));
  will-change: transform;
}
.pet-dog-speech {
  position: absolute;
  top: 0; left: 0;
  padding: 5px 11px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.97);
  color: #2d3748;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.18);
  opacity: 0;
  transition: opacity 0.18s ease;
  will-change: transform;
}
.pet-dog-speech::after {
  content: '';
  position: absolute;
  left: 50%; bottom: -5px;
  width: 10px; height: 10px;
  background: rgba(255, 255, 255, 0.97);
  transform: translateX(-50%) rotate(45deg);
}
</style>
