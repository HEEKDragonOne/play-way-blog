<script setup>
/** 鼠标点击特效：烟花爆炸 + 飘字 */
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  config: {
    type: Object,
    default: () => ({}),
  },
})

/** 后台未配置文字时的兜底内容（与参考文章一致） */
const DEFAULT_TEXTS = [
  '富强', '民主', '文明', '和谐', '自由', '平等',
  '公正', '法治', '爱国', '敬业', '诚信', '友善',
]
const FIREWORK_COLORS = ['#FF1461', '#18FF92', '#5A87FF', '#FBF38C']
const PARTICLE_COUNT = 30
/** 同时存活的粒子上限：快速连点时裁剪最旧的，避免全屏 canvas 每帧绘制量失控 */
const MAX_PARTICLES = 240
/** 同屏飘字节点上限：防止短时间堆出大量 DOM */
const MAX_TEXT_NODES = 24

const canvasEl = ref(null)

const fireworksEnabled = computed(() => props.config?.fireworksEnabled === true)
const textEnabled = computed(() => props.config?.textEnabled === true)
const textList = computed(() => {
  const list = props.config?.texts
  return Array.isArray(list) && list.length ? list : DEFAULT_TEXTS
})
const randomColor = computed(() => props.config?.randomColor !== false)

let ctx = null
let viewWidth = 0
let viewHeight = 0
let particles = []
let rafId = 0
let textIndex = 0
let lastTouchAt = 0
const activeTexts = new Set()

function removeText(span) {
  if (!activeTexts.delete(span)) return
  span.remove()
}

function random(min, max) {
  return min + Math.random() * (max - min)
}

function pick(list) {
  return list[Math.floor(Math.random() * list.length)]
}

/** anime.js easeOutExpo 的等价实现 */
function easeOutExpo(t) {
  return t === 1 ? 1 : 1 - Math.pow(2, -10 * t)
}

function resizeCanvas() {
  const canvas = canvasEl.value
  if (!canvas) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  viewWidth = window.innerWidth
  viewHeight = window.innerHeight
  canvas.width = Math.floor(viewWidth * dpr)
  canvas.height = Math.floor(viewHeight * dpr)
  canvas.style.width = `${viewWidth}px`
  canvas.style.height = `${viewHeight}px`
  ctx = canvas.getContext('2d')
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
}

function createParticle(x, y, start) {
  const angle = random(0, 360) * Math.PI / 180
  const distance = random(50, 180) * (Math.random() < 0.5 ? -1 : 1)
  return {
    x0: x,
    y0: y,
    x1: x + distance * Math.cos(angle),
    y1: y + distance * Math.sin(angle),
    radius: random(16, 32),
    color: pick(FIREWORK_COLORS),
    start,
    duration: random(1200, 1800),
  }
}

function render(now) {
  rafId = 0
  if (!ctx) return
  ctx.clearRect(0, 0, viewWidth, viewHeight)

  particles = particles.filter((p) => now - p.start < p.duration)

  for (const p of particles) {
    const t = Math.min((now - p.start) / p.duration, 1)
    const eased = easeOutExpo(t)
    ctx.beginPath()
    ctx.arc(
      p.x0 + (p.x1 - p.x0) * eased,
      p.y0 + (p.y1 - p.y0) * eased,
      Math.max(0.1, p.radius + (0.1 - p.radius) * eased),
      0,
      Math.PI * 2,
      true,
    )
    ctx.fillStyle = p.color
    ctx.fill()
  }

  if (particles.length) rafId = requestAnimationFrame(render)
}

function launchFireworks(x, y) {
  if (!ctx) resizeCanvas()
  const start = performance.now()
  for (let i = 0; i < PARTICLE_COUNT; i += 1) {
    particles.push(createParticle(x, y, start))
  }
  // 超出上限时丢弃最早的一批，保证每帧绘制量恒定
  if (particles.length > MAX_PARTICLES) particles.splice(0, particles.length - MAX_PARTICLES)
  if (!rafId) rafId = requestAnimationFrame(render)
}

function showClickText(clientX, clientY) {
  // 达到上限先移除最早的节点，保证同屏飘字数量恒定
  if (activeTexts.size >= MAX_TEXT_NODES) {
    const oldest = activeTexts.values().next().value
    if (oldest) removeText(oldest)
  }
  const span = document.createElement('span')
  span.className = 'click-text-effect'
  span.textContent = textList.value[textIndex % textList.value.length]
  textIndex += 1
  span.style.left = `${clientX + window.scrollX}px`
  span.style.top = `${clientY + window.scrollY - 20}px`
  span.style.color = randomColor.value
    ? `rgb(${~~(255 * Math.random())},${~~(255 * Math.random())},${~~(255 * Math.random())})`
    : '#FF0000'
  document.body.appendChild(span)
  activeTexts.add(span)
  span.addEventListener('animationend', () => removeText(span), { once: true })
  // 动画事件未触发时兜底清理，避免长期积累 DOM 节点
  window.setTimeout(() => removeText(span), 3200)
}

/** 链接、按钮、输入框和桌宠自身不触发特效，避免干扰交互 */
function isInteractive(target) {
  return target instanceof Element && target.closest(
    'a, button, input, textarea, select, [contenteditable="true"], .pet-dog-root, [data-no-click-effect]',
  )
}

function handleClick(event, point) {
  if (!fireworksEnabled.value && !textEnabled.value) return
  if (event.button != null && event.button !== 0) return
  if (isInteractive(event.target)) return
  if (typeof point?.clientX !== 'number' || typeof point?.clientY !== 'number') return

  if (fireworksEnabled.value) launchFireworks(point.clientX, point.clientY)
  if (textEnabled.value) showClickText(point.clientX, point.clientY)
}

function onMouseDown(event) {
  // 移动端 touchstart 后浏览器可能补发 mousedown，去重避免双份特效
  if (Date.now() - lastTouchAt < 600) return
  handleClick(event, event)
}

function onTouchStart(event) {
  lastTouchAt = Date.now()
  if (event.touches.length) handleClick(event, event.touches[0])
}

onMounted(() => {
  resizeCanvas()
  window.addEventListener('mousedown', onMouseDown, true)
  window.addEventListener('touchstart', onTouchStart, { passive: true, capture: true })
  window.addEventListener('resize', resizeCanvas)
})

onBeforeUnmount(() => {
  window.removeEventListener('mousedown', onMouseDown, true)
  window.removeEventListener('touchstart', onTouchStart, true)
  window.removeEventListener('resize', resizeCanvas)
  if (rafId) cancelAnimationFrame(rafId)
  activeTexts.forEach((span) => span.remove())
  activeTexts.clear()
})
</script>

<template>
  <canvas ref="canvasEl" class="click-fireworks" aria-hidden="true" />
</template>

<style scoped>
.click-fireworks {
  position: fixed;
  inset: 0;
  z-index: 9990;
  pointer-events: none;
}
</style>
