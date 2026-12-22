<script setup>
import { NIcon } from 'naive-ui'

defineProps({
  label: { type: String, required: true },
  value: { type: [Number, String], required: true },
  hint: { type: String, default: '' },
  color: { type: String, default: '#30a9de' },
  icon: { type: Object, default: null },
})
</script>

<template>
  <n-card class="stat-card" :bordered="false">
    <div class="stat-body">
      <div class="stat-icon" :style="{ '--stat-color': color }">
        <n-icon v-if="icon" :component="icon" :size="24" />
      </div>
      <div class="stat-info">
        <div class="stat-label">{{ label }}</div>
        <div class="stat-value">{{ value }}</div>
        <div v-if="hint" class="stat-hint">{{ hint }}</div>
      </div>
    </div>
  </n-card>
</template>

<style scoped>
.stat-card {
  border-radius: var(--radius-md) !important;
  box-shadow: var(--shadow-sm) !important;
  border: 1px solid var(--border) !important;
  overflow: hidden;
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md) !important;
  border-color: color-mix(in srgb, var(--stat-color) 40%, var(--border)) !important;
}

.stat-body {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 4px 2px;
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 14px;
  flex-shrink: 0;
  color: var(--stat-color);
  background: color-mix(in srgb, var(--stat-color) 14%, transparent);
  position: relative;
}

.stat-icon::after {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.18), transparent 60%);
}

.stat-label {
  font-size: 12.5px;
  color: var(--text-3);
  font-weight: 500;
}

.stat-value {
  margin-top: 3px;
  font-size: 27px;
  font-weight: 680;
  line-height: 1.15;
  color: var(--text-1);
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.5px;
}

.stat-hint {
  margin-top: 5px;
  font-size: 11.5px;
  color: var(--text-3);
}
</style>
