<script setup>
import { computed, ref } from 'vue'
import { NButton, NIcon, NSpin, useMessage } from 'naive-ui'
import { CloudUploadOutline, CloseCircleOutline, ImageOutline } from '@vicons/ionicons5'
import { resolveImageUrl, uploadImage } from '@/api/blog'

const props = defineProps({
  /** 绑定的图片值：objectKey 或完整 url */
  modelValue: { type: String, default: '' },
  /** 占位提示文字 */
  placeholder: { type: String, default: '点击或拖拽上传图片' },
  /** 预览图样式：square（封面）或 round（头像） */
  shape: { type: String, default: 'square' },
  /** 预览框宽度（px） */
  width: { type: Number, default: 160 },
  /** 预览框高度（px） */
  height: { type: Number, default: 100 },
  /** 允许的图片最大体积（MB） */
  maxSizeMb: { type: Number, default: 20 },
  /**
   * 可选：上传成功后立即持久化的异步回调，签名 (url: string) => Promise<void>。
   * 传入后头像类字段可“上传即保存”，无需用户再点整体保存按钮。
   */
  persist: { type: Function, default: null },
})
const emit = defineEmits(['update:modelValue', 'persisted'])

const message = useMessage()
const fileInput = ref(null)
const uploading = ref(false)
const dragging = ref(false)

const previewUrl = computed(() => resolveImageUrl(props.modelValue))

function openPicker() {
  if (uploading.value) return
  fileInput.value?.click()
}

function onFileChange(event) {
  const file = event.target.files?.[0]
  if (file) upload(file)
  // 重置 input，允许重复选同一文件
  event.target.value = ''
}

function onDrop(event) {
  dragging.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) upload(file)
}

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']

async function upload(file) {
  if (!ALLOWED_TYPES.includes(file.type)) {
    message.error('仅支持 JPG、PNG、WebP 格式的图片')
    return
  }
  if (file.size > props.maxSizeMb * 1024 * 1024) {
    message.error(`图片不能超过 ${props.maxSizeMb}MB`)
    return
  }
  uploading.value = true
  try {
    const result = await uploadImage(file)
    // 优先存 url（可直接用于 img src），后端已返回
    const value = result.url || result.objectKey
    emit('update:modelValue', value)
    // 立即持久化（头像场景）：让“上传即生效”，避免只上传未点保存导致列表看不到头像
    if (typeof props.persist === 'function') {
      await props.persist(value)
      emit('persisted', value)
      message.success('图片已上传并保存')
    } else {
      message.success('图片已上传，请点击保存按钮生效')
    }
  } catch (error) {
    message.error(`上传失败：${error.message}`)
  } finally {
    uploading.value = false
  }
}

function clear() {
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="image-upload">
    <div
      class="upload-preview"
      :class="[shape === 'round' ? 'is-round' : 'is-square', { 'is-dragging': dragging, 'has-image': !!previewUrl }]"
      :style="{ width: `${width}px`, height: `${shape === 'round' ? width : height}px` }"
      @click="openPicker"
      @dragover.prevent="dragging = true"
      @dragleave.prevent="dragging = false"
      @drop.prevent="onDrop"
    >
      <img v-if="previewUrl" :src="previewUrl" alt="预览" />
      <div v-else class="placeholder">
        <n-icon :component="ImageOutline" :size="22" />
        <span>图片</span>
      </div>
      <n-spin v-if="uploading" :size="26" class="upload-spin" />
      <button v-if="previewUrl && !uploading" type="button" class="clear-btn" title="移除图片" @click.stop="clear">
        <n-icon :component="CloseCircleOutline" :size="18" />
      </button>
    </div>
    <div class="upload-side">
      <n-button size="tiny" :disabled="uploading" @click="openPicker">
        <template #icon>
          <n-icon :component="CloudUploadOutline" />
        </template>
        {{ uploading ? '上传中…' : '上传图片' }}
      </n-button>
      <span class="upload-tip">{{ placeholder }}</span>
      <span class="upload-tip">支持 JPG/PNG/WebP，≤ {{ maxSizeMb }}MB</span>
    </div>
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      class="file-input"
      @change="onFileChange"
    />
  </div>
</template>

<style scoped>
.image-upload {
  display: flex;
  align-items: center;
  gap: 14px;
}

.upload-preview {
  position: relative;
  flex-shrink: 0;
  border: 1px dashed var(--border-strong);
  background: var(--bg-subtle);
  cursor: pointer;
  overflow: hidden;
  border-radius: 8px;
  transition: border-color 0.2s, background 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
}

.upload-preview.is-round {
  border-radius: 50%;
}

.upload-preview:hover,
.upload-preview.is-dragging {
  border-color: var(--brand);
  background: var(--brand-soft);
}

.upload-preview.has-image {
  border-style: solid;
}

.upload-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: var(--text-3);
  font-size: 12px;
}

.upload-spin {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--upload-mask, rgba(255, 255, 255, 0.72));
}

.clear-btn {
  position: absolute;
  top: 2px;
  right: 2px;
  border: none;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  border-radius: 50%;
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
}

.clear-btn:hover {
  background: var(--danger);
}

.upload-side {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
}

.upload-tip {
  font-size: 11.5px;
  color: var(--text-3);
}

.file-input {
  display: none;
}
</style>
