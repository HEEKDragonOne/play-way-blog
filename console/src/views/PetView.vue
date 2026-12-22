<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NDivider,
  NForm,
  NFormItem,
  NGrid,
  NGridItem,
  NIcon,
  NInput,
  NInputNumber,
  NSwitch,
  NTabPane,
  NTabs,
  useDialog,
  useMessage,
} from 'naive-ui'
import { CheckmarkOutline, RefreshOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi } from '@/api/blog'

const message = useMessage()
const dialog = useDialog()

const loading = ref(false)
const saving = ref(false)
const enabled = ref(true)
const form = ref(null)
const jsonText = ref('')
const jsonError = ref('')
const updatedAt = ref('')

const MESSAGE_POOL_KEYS = [
  { key: 'click', label: '摸摸 / 打招呼' },
  { key: 'random', label: '随机闲聊' },
  { key: 'focusEnd', label: '专注结束' },
  { key: 'sleep', label: '打盹' },
  { key: 'drag', label: '拖拽' },
  { key: 'alert', label: '警戒' },
  { key: 'angry', label: '生气' },
  { key: 'attack', label: '攻击' },
]

function clone(value) {
  return value == null ? null : JSON.parse(JSON.stringify(value))
}

/** 兼容历史配置：缺失的节点用系统默认值补齐，不改动已保存内容 */
function normalizeConfig(config) {
  const result = clone(config) || {}
  result.display = { scale: 0.82, opacity: 1, ...(result.display || {}) }
  result.roaming = {
    enabled: true,
    speed: 105,
    pauseMinMs: 900,
    pauseMaxMs: 2200,
    actionChance: 0.55,
    interactionRadius: 260,
    interactionCooldownMs: 5000,
    ...(result.roaming || {}),
  }
  const security = result.security || {}
  result.security = {
    behaviorDetection: true,
    ...security,
    decayMs: { 1: 9000, 2: 11000, 3: 7000, ...(security.decayMs || {}) },
    thresholds: {
      tabSwitchesForAngry: 4,
      copyEventsForAngry: 5,
      rapidClickCount: 9,
      devtoolsEnabled: true,
      ...(security.thresholds || {}),
    },
  }
  result.messages = { ...(result.messages || {}) }
  result.rules = Array.isArray(result.rules) ? result.rules : []
  return result
}

function syncJson() {
  jsonText.value = JSON.stringify(form.value, null, 2)
  jsonError.value = ''
}

/** 把高级 JSON 编辑框的内容应用回表单 */
function applyJson() {
  try {
    const parsed = JSON.parse(jsonText.value)
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('根节点必须是 JSON 对象')
    }
    form.value = normalizeConfig(parsed)
    jsonError.value = ''
    return true
  } catch (error) {
    jsonError.value = error.message
    message.error(`JSON 格式错误：${error.message}`)
    return false
  }
}

watch(form, () => {
  // 表单改动同步到 JSON 视图，保证两种编辑方式始终一致
  if (form.value) syncJson()
}, { deep: true })

const rules = computed(() => form.value?.rules || [])

function poolText(key) {
  const pool = form.value?.messages?.[key]
  return Array.isArray(pool) ? pool.join('\n') : ''
}

function setPool(key, text) {
  if (!form.value) return
  form.value.messages[key] = String(text || '')
    .split('\n')
    .map((line) => line.trim())
    .filter(Boolean)
}

async function load() {
  loading.value = true
  try {
    const data = await blogApi.getPetConfig()
    enabled.value = data.enabled !== false
    form.value = normalizeConfig(data.config)
    updatedAt.value = data.updateTime || ''
    syncJson()
  } catch (error) {
    message.error(`加载看门狗配置失败：${error.message}`)
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.value || !applyJson()) return
  saving.value = true
  try {
    await blogApi.savePetConfig({ enabled: enabled.value, config: form.value })
    message.success('看门狗配置已保存，前台刷新后生效')
    await load()
  } catch (error) {
    message.error(`保存失败：${error.message}`)
  } finally {
    saving.value = false
  }
}

function reset() {
  dialog.warning({
    title: '恢复默认配置',
    content: '将前台展示开关、风控参数、规则与台词全部恢复为系统默认值，确定继续吗？',
    positiveText: '恢复默认',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.resetPetConfig()
        await load()
        message.success('已恢复系统默认配置')
      } catch (error) {
        message.error(`恢复失败：${error.message}`)
      }
    },
  })
}

onMounted(load)
</script>

<template>
  <div class="page">
    <PageHeader title="看门狗设置" description="配置前台桌宠的展示开关、风控行为与互动规则">
      <template #actions>
        <n-button secondary @click="reset">
          <template #icon>
            <n-icon :component="RefreshOutline" />
          </template>
          恢复默认
        </n-button>
        <n-button type="primary" :loading="saving" @click="save">
          <template #icon>
            <n-icon :component="CheckmarkOutline" />
          </template>
          保存配置
        </n-button>
      </template>
    </PageHeader>

    <n-alert type="info" :bordered="false" style="margin-bottom: 16px">
      关闭「前台展示」后，前台不会加载宠物脚本，所有互动与风控特效都不会出现。
      其余参数由后台统一维护，前台只读取接口返回值，不再依赖代码里的默认值。
      <span v-if="updatedAt"> 最近更新：{{ updatedAt }}</span>
    </n-alert>

    <n-card :bordered="false" class="page-card">
      <n-form label-placement="left" label-width="160" style="max-width: 760px; padding: 8px 0">
        <n-form-item label="前台展示看门狗">
          <n-switch v-model:value="enabled" />
          <span class="field-hint">{{ enabled ? '前台可见' : '前台隐藏' }}</span>
        </n-form-item>
      </n-form>

      <n-tabs v-if="form" type="line" animated>
        <n-tab-pane name="display" tab="展示与外观">
          <n-form label-placement="left" label-width="160" style="max-width: 760px; padding-top: 12px">
            <n-form-item label="宠物大小">
              <n-input-number
                v-model:value="form.display.scale"
                :min="0.5"
                :max="1.6"
                :step="0.02"
                style="width: 240px"
              />
            </n-form-item>
            <n-form-item label="不透明度">
              <n-input-number
                v-model:value="form.display.opacity"
                :min="0.4"
                :max="1"
                :step="0.05"
                style="width: 240px"
              />
            </n-form-item>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="roaming" tab="漫游行为">
          <n-alert type="info" :bordered="false" style="margin: 12px 0">
            默认行为：无人互动时小狗几乎一直在页面里走动。开启后持续漫步，到站短暂停顿并可说句话/挥挥手；
            用户点击、拖拽或把鼠标移到它附近时会自动停下来交互，冷却结束后继续散步。
          </n-alert>
          <n-form label-placement="left" label-width="170" style="max-width: 780px; padding-top: 8px">
            <n-form-item label="持续漫游">
              <n-switch v-model:value="form.roaming.enabled" />
              <span class="field-hint">{{ form.roaming.enabled ? '无互动时一直在走' : '原地待机，不自动走动' }}</span>
            </n-form-item>
            <n-form-item label="走动速度（px/s）">
              <n-input-number v-model:value="form.roaming.speed" :min="30" :max="300" :step="5" style="width: 220px" />
            </n-form-item>
            <n-divider style="margin: 8px 0 16px" />
            <n-form-item label="到站停顿（毫秒）">
              <n-input-number v-model:value="form.roaming.pauseMinMs" :min="0" :step="100" style="width: 150px" />
              <span style="margin: 0 8px">~</span>
              <n-input-number v-model:value="form.roaming.pauseMaxMs" :min="0" :step="100" style="width: 150px" />
            </n-form-item>
            <n-form-item label="停顿时说话/挥手概率">
              <n-input-number
                v-model:value="form.roaming.actionChance"
                :min="0" :max="1" :step="0.05"
                style="width: 220px"
              />
              <span class="field-hint">0 从不，1 每次都做</span>
            </n-form-item>
            <n-divider style="margin: 8px 0 16px" />
            <n-form-item label="互动感应半径（px）">
              <n-input-number v-model:value="form.roaming.interactionRadius" :min="0" :max="800" :step="20" style="width: 220px" />
              <span class="field-hint">鼠标进入该范围视为互动</span>
            </n-form-item>
            <n-form-item label="互动后恢复散步（毫秒）">
              <n-input-number v-model:value="form.roaming.interactionCooldownMs" :min="1000" :step="500" style="width: 220px" />
              <span class="field-hint">停止互动后多久重新走动</span>
            </n-form-item>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="security" tab="风控看门">
          <n-form label-placement="left" label-width="190" style="max-width: 780px; padding-top: 12px">
            <n-form-item label="前端行为检测">
              <n-switch v-model:value="form.security.behaviorDetection" />
              <span class="field-hint">关闭后只响应外部注入的风控事件</span>
            </n-form-item>
            <n-divider style="margin: 8px 0 16px" />
            <n-form-item label="警戒持续（毫秒）">
              <n-input-number v-model:value="form.security.decayMs['1']" :min="1000" :step="500" style="width: 220px" />
            </n-form-item>
            <n-form-item label="生气持续（毫秒）">
              <n-input-number v-model:value="form.security.decayMs['2']" :min="1000" :step="500" style="width: 220px" />
            </n-form-item>
            <n-form-item label="攻击持续（毫秒）">
              <n-input-number v-model:value="form.security.decayMs['3']" :min="1000" :step="500" style="width: 220px" />
            </n-form-item>
            <n-divider style="margin: 8px 0 16px" />
            <n-form-item label="切页几次升级生气">
              <n-input-number
                v-model:value="form.security.thresholds.tabSwitchesForAngry"
                :min="1"
                :max="50"
                style="width: 220px"
              />
            </n-form-item>
            <n-form-item label="复制几次升级生气">
              <n-input-number
                v-model:value="form.security.thresholds.copyEventsForAngry"
                :min="1"
                :max="50"
                style="width: 220px"
              />
            </n-form-item>
            <n-form-item label="一秒内点击次数阈值">
              <n-input-number
                v-model:value="form.security.thresholds.rapidClickCount"
                :min="2"
                :max="100"
                style="width: 220px"
              />
            </n-form-item>
            <n-form-item label="检测开发者工具">
              <n-switch v-model:value="form.security.thresholds.devtoolsEnabled" />
            </n-form-item>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="rules" tab="行为规则">
          <p class="section-hint">规则开关、优先级与冷却可直接改；条件、动作与状态细节请在「高级 JSON」中编辑。</p>
          <div class="rule-list">
            <div v-for="(rule, index) in rules" :key="rule.id || index" class="rule-item">
              <div class="rule-head">
                <strong>{{ rule.name || rule.id || `规则 ${index + 1}` }}</strong>
                <n-switch v-model:value="rule.enabled" />
              </div>
              <n-grid :cols="24" :x-gap="12" style="margin-top: 10px">
                <n-grid-item span="24 s:8">
                  <n-form-item label="优先级" label-placement="top">
                    <n-input-number v-model:value="rule.priority" :min="0" style="width: 100%" />
                  </n-form-item>
                </n-grid-item>
                <n-grid-item span="24 s:8">
                  <n-form-item label="冷却（毫秒）" label-placement="top">
                    <n-input-number v-model:value="rule.cooldownMs" :min="0" :step="100" style="width: 100%" />
                  </n-form-item>
                </n-grid-item>
                <n-grid-item span="24 s:8">
                  <n-form-item label="命中后停止匹配" label-placement="top">
                    <n-switch v-model:value="rule.stopOnMatch" />
                  </n-form-item>
                </n-grid-item>
              </n-grid>
            </div>
          </div>
        </n-tab-pane>

        <n-tab-pane name="messages" tab="台词文案">
          <p class="section-hint">每行一句，留空表示使用默认台词；保存后前台按列表随机播放。</p>
          <n-grid :cols="24" :x-gap="16" :y-gap="12" responsive="screen" item-responsive>
            <n-grid-item v-for="pool in MESSAGE_POOL_KEYS" :key="pool.key" span="24 s:12">
              <n-form-item :label="pool.label" label-placement="top">
                <n-input
                  type="textarea"
                  :value="poolText(pool.key)"
                  :autosize="{ minRows: 3, maxRows: 6 }"
                  :placeholder="pool.label"
                  @update:value="setPool(pool.key, $event)"
                />
              </n-form-item>
            </n-grid-item>
          </n-grid>
        </n-tab-pane>

        <n-tab-pane name="json" tab="高级 JSON">
          <n-alert v-if="jsonError" type="error" :bordered="false" style="margin-bottom: 12px">
            {{ jsonError }}
          </n-alert>
          <p class="section-hint">这里是最终提交给前台的完整配置。改动其它页签会自动同步到这里，也可以直接编辑后保存。</p>
          <n-input
            v-model:value="jsonText"
            type="textarea"
            :autosize="{ minRows: 18, maxRows: 32 }"
            spellcheck="false"
            style="font-family: ui-monospace, Menlo, Consolas, monospace; font-size: 12px"
          />
        </n-tab-pane>
      </n-tabs>
    </n-card>
  </div>
</template>

<style scoped>
.field-hint {
  margin-left: 12px;
  font-size: 12px;
  color: var(--text-3);
}

.section-hint {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.6;
}

.rule-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 12px;
}

.rule-item {
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 12px 14px;
}

.rule-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.rule-head strong {
  font-size: 13px;
  color: var(--text-1);
}
</style>
