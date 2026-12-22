/** 桌面宠物配置：动画与交互规则的默认参数 */

export const SHEET = '/sprites/corgi-pixel.webp'

/** 图集规格：8 列 × 9 行，每格 192×208 */
export const CELL = { w: 192, h: 208, cols: 8, rows: 9 }

/**
 * 九行动画（官方标准动作顺序）
 * count 为实测有效帧数（尾部全透明格不播）
 */
export const ANIMATIONS = {
  idle: { name: '待机', row: 0, count: 6, fps: 5, type: 'default' },
  runRight: { name: '向右跑', row: 1, count: 8, fps: 12, type: 'loop', hold: true },
  runLeft: { name: '向左跑', row: 2, count: 8, fps: 12, type: 'loop', hold: true },
  wave: { name: '打招呼', row: 3, count: 4, fps: 6, type: 'once', durationMs: 700 },
  jump: { name: '跳跃', row: 4, count: 5, fps: 8, type: 'once', durationMs: 650 },
  failed: { name: '沮丧', row: 5, count: 8, fps: 7, type: 'once', durationMs: 1200 },
  waiting: { name: '等待', row: 6, count: 6, fps: 5, type: 'loop' },
  busy: { name: '忙碌', row: 7, count: 6, fps: 8, type: 'loop' },
  review: { name: '观察鼠标', row: 8, count: 6, fps: 6, type: 'keyframe' },
  // 风控情绪动作：使用独立生成的同画风素材（非图集行）
  alert: { name: '警戒', sprite: '/sprites/corgi-angry.png', count: 1, fps: 1, type: 'once', durationMs: 1400, effect: 'alert' },
  angry: { name: '愤怒', sprite: '/sprites/corgi-angry.png', count: 1, fps: 1, type: 'loop', hold: true, effect: 'angry' },
  attack: { name: '攻击', sprite: '/sprites/corgi-attack.png', count: 1, fps: 1, type: 'once', durationMs: 900, effect: 'attack' },
}

export const MESSAGE_POOLS = {
  click: ['汪汪！', '好开心~', '你在叫我吗？', '摸摸我嘛~', '汪！'],
  random: ['今天也要加油呀', '好无聊呀…', '摇尾巴中~', '汪~', '主人在忙吗？', '伸个懒腰~'],
  focusEnd: ['休息好了，开始工作吧！', '专注结束啦~', '伸个懒腰继续吧'],
  sleep: ['困了…先眯一会儿', 'ZZZ…', '别打扰我睡觉'],
  drag: ['哎哟！', '放我下来~', '汪！'],
  alert: ['嗯？', '有情况…', '你在干嘛？', '盯——'],
  angry: ['汪汪！！', '别搞事！', '我很凶的！', '再试试看？', '哼！'],
  attack: ['看我不咬你！', '汪！！', '冲啊——', '别跑！'],
}

/**
 * 默认规则集
 * 条件 type: click / dblclick / rightClick / dragStart / dragEnd /
 *            mouseEnter / mouseLeave / mouseMove / mouseStill / idle /
 *            randomTimer / timer / pomodoroComplete / appStart
 * 筛选 field: distanceToPetCenter / insidePet / stillDurationMs /
 *             dragDistance / mouseAngleProgress / currentHour
 */
/** 风控威胁等级：0 平静 / 1 警戒 / 2 生气 / 3 攻击 */
export const THREAT_LEVELS = {
  0: { key: 'calm', name: '平静', anim: 'idle' },
  1: { key: 'alert', name: '警戒', anim: 'alert' },
  2: { key: 'angry', name: '生气', anim: 'angry' },
  3: { key: 'attack', name: '攻击', anim: 'attack' },
}

export const DEFAULT_RULES = [
  {
    id: 'threat-attack',
    name: '风控 · 攻击',
    enabled: true,
    priority: 200,
    cooldownMs: 2500,
    stopOnMatch: true,
    conditions: [
      { type: 'threat', required: true, filters: [{ field: 'threatLevel', operator: '>=', value: 3 }] },
    ],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'attack', interrupt: true },
      { type: 'randomMessage', pool: 'attack', durationMs: 1500 },
    ],
  },
  {
    id: 'threat-angry',
    name: '风控 · 生气',
    enabled: true,
    priority: 190,
    cooldownMs: 2000,
    stopOnMatch: true,
    conditions: [
      { type: 'threat', required: true, filters: [{ field: 'threatLevel', operator: '>=', value: 2 }] },
    ],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'angry', interrupt: true },
      { type: 'randomMessage', pool: 'angry', durationMs: 1600 },
    ],
  },
  {
    id: 'threat-alert',
    name: '风控 · 警戒',
    enabled: true,
    priority: 180,
    cooldownMs: 1800,
    stopOnMatch: true,
    conditions: [
      { type: 'threat', required: true, filters: [{ field: 'threatLevel', operator: '>=', value: 1 }] },
    ],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'alert', interrupt: true },
      { type: 'randomMessage', pool: 'alert', durationMs: 1500 },
    ],
  },
  {
    id: 'click-greeting',
    name: '点击打招呼',
    enabled: true,
    priority: 50,
    cooldownMs: 4000,
    stopOnMatch: true,
    conditions: [{ type: 'click', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [
      { type: 'randomAnimation', pool: ['wave', 'jump', 'failed'], interrupt: true },
      { type: 'randomMessage', pool: 'click', durationMs: 1800 },
    ],
  },
  {
    id: 'right-click-panel',
    name: '右键打开面板',
    enabled: true,
    priority: 100,
    cooldownMs: 500,
    stopOnMatch: true,
    conditions: [{ type: 'rightClick', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [{ type: 'openPanel' }],
  },
  {
    id: 'drag-start',
    name: '拖动开始',
    enabled: true,
    priority: 90,
    cooldownMs: 0,
    stopOnMatch: true,
    conditions: [{ type: 'dragStart', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [{ type: 'playAnimation', animation: 'jump', interrupt: true }],
  },
  {
    id: 'drag-end',
    name: '拖动结束',
    enabled: true,
    priority: 90,
    cooldownMs: 1500,
    stopOnMatch: true,
    conditions: [{ type: 'dragEnd', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'failed', interrupt: true },
      { type: 'randomMessage', pool: 'drag', durationMs: 1400 },
    ],
  },
  {
    id: 'focus-mode',
    name: '双击 · 专注模式',
    enabled: true,
    priority: 80,
    cooldownMs: 35000,
    stopOnMatch: true,
    conditions: [{ type: 'dblclick', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [
      { type: 'pomodoro', command: 'start', durationMs: 30000, label: '专注' },
      { type: 'showMessage', text: '专注 30 秒，我不打扰你啦', durationMs: 2200 },
      { type: 'playAnimation', animation: 'waiting', interrupt: true },
    ],
  },
  {
    id: 'focus-end',
    name: '专注结束',
    enabled: true,
    priority: 85,
    cooldownMs: 7000,
    stopOnMatch: true,
    conditions: [{ type: 'pomodoroComplete', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [
      { type: 'randomMessage', pool: 'focusEnd', durationMs: 2200 },
      { type: 'playAnimation', animation: 'wave', interrupt: true },
    ],
  },
  {
    id: 'mouse-tracking',
    name: '移动追踪（状态型）',
    enabled: true,
    priority: 30,
    cooldownMs: 0,
    stopOnMatch: false,
    conditions: [
      {
        type: 'mouseMove',
        required: true,
        filters: [{ field: 'distanceToPetCenter', operator: '<', value: 240 }],
        sustainMs: 4000,
      },
    ],
    strategy: 'sequence',
    actions: [{ type: 'playAnimation', animation: 'review', interrupt: true }],
    state: {
      exitConditions: [
        {
          type: 'mouseMove',
          required: false,
          filters: [{ field: 'distanceToPetCenter', operator: '>', value: 420 }],
          sustainMs: 3000,
        },
        {
          type: 'mouseStill',
          required: false,
          filters: [{ field: 'stillDurationMs', operator: '>', value: 3500 }],
          sustainMs: 0,
        },
      ],
      exitActions: [{ type: 'playAnimation', animation: 'idle', interrupt: true }],
      continuous: true,
    },
  },
  {
    id: 'random-interaction',
    name: '随机互动',
    enabled: true,
    priority: 10,
    cooldownMs: 6000,
    stopOnMatch: false,
    // 散步由 roaming 状态机持续驱动；这里只做原地说话/挥手等点缀，避免两套移动打架
    conditions: [{ type: 'randomTimer', required: true, filters: [], minMs: 12000, maxMs: 24000 }],
    strategy: 'random',
    actions: [
      { type: 'playAnimation', animation: 'wave' },
      { type: 'randomMessage', pool: 'random', durationMs: 1800 },
      { type: 'playAnimation', animation: 'busy' },
    ],
  },
  {
    id: 'idle-sleep',
    name: '闲置打盹',
    enabled: true,
    priority: 5,
    cooldownMs: 30000,
    stopOnMatch: false,
    conditions: [{ type: 'idle', required: true, filters: [{ field: 'idleMs', operator: '>', value: 25000 }] }],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'waiting', interrupt: true },
      { type: 'randomMessage', pool: 'sleep', durationMs: 2000 },
    ],
  },
  {
    id: 'mouse-enter-shy',
    name: '鼠标靠近打招呼',
    enabled: false,
    priority: 30,
    cooldownMs: 8000,
    stopOnMatch: false,
    conditions: [{ type: 'mouseEnter', required: true, filters: [] }],
    strategy: 'sequence',
    actions: [
      { type: 'playAnimation', animation: 'wave', interrupt: true },
      { type: 'showMessage', text: '嗨！', durationMs: 1500 },
    ],
  },
]

/**
 * 离线兜底配置。正常运行时前台只使用后台 /api/blog/pet-config 返回的配置，
 * 这里的默认值仅用于接口暂不可达时的结构参考，不参与展示开关判断。
 */
/**
 * 持续漫游参数。默认行为：无人互动时几乎一直在页面里走动，
 * 到站短暂停顿并可说句话/挥手；用户互动时暂停散步，安静把动作演完。
 */
export const DEFAULT_ROAMING = {
  enabled: true,
  speed: 105,            // 移动速度 px/s
  pauseMinMs: 900,       // 到站最短停顿
  pauseMaxMs: 2200,      // 到站最长停顿
  actionChance: 0.55,    // 停顿时说话/挥手的概率
  interactionRadius: 260,// 鼠标进入该半径视为互动
  interactionCooldownMs: 5000, // 互动结束后多久恢复散步
}

export const DEFAULT_CONFIG = {
  schemaVersion: 2,
  petId: 'pixel-corgi',
  display: { scale: 0.82, opacity: 1 },
  roaming: DEFAULT_ROAMING,
  security: {
    behaviorDetection: true,
    decayMs: { 1: 9000, 2: 11000, 3: 7000 },
    thresholds: {
      tabSwitchesForAngry: 4,
      copyEventsForAngry: 5,
      rapidClickCount: 9,
      devtoolsEnabled: true,
    },
  },
  messages: MESSAGE_POOLS,
  animations: ANIMATIONS,
  rules: DEFAULT_RULES,
}

/**
 * 后台配置与兜底默认值合并。
 * 动画表由素材决定，不接受后台覆盖；规则/台词按后台整份替换。
 *
 * @param {Object|null} remote 后台返回的配置
 * @returns {Object} 运行时完整配置
 */
export function mergePetConfig(remote) {
  const merged = JSON.parse(JSON.stringify(DEFAULT_CONFIG))
  if (!remote || typeof remote !== 'object') return merged
  if (remote.display && typeof remote.display === 'object') {
    Object.assign(merged.display, remote.display)
  }
  if (remote.roaming && typeof remote.roaming === 'object') {
    Object.assign(merged.roaming, remote.roaming)
  }
  if (remote.security && typeof remote.security === 'object') {
    const security = remote.security
    merged.security = {
      ...merged.security,
      ...security,
      decayMs: { ...merged.security.decayMs, ...(security.decayMs || {}) },
      thresholds: { ...merged.security.thresholds, ...(security.thresholds || {}) },
    }
  }
  if (remote.messages && typeof remote.messages === 'object') {
    merged.messages = { ...merged.messages, ...remote.messages }
  }
  if (Array.isArray(remote.rules)) merged.rules = remote.rules
  return merged
}
