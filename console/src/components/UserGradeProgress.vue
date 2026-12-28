<template>
  <div v-if="grade" :class="compact ? 'user-grade-compact' : 'user-grade-progress'">
    <div class="grade-header">
      <span class="grade-badge">{{ grade.levelCode || `L${grade.levelId}` }}</span>
      <span class="grade-name">{{ grade.levelName || '—' }}</span>
      <span v-if="!compact" class="grade-exp">累计经验 {{ formatScore(grade.totalScore) }}</span>
    </div>
    <div class="grade-track">
      <div class="grade-fill" :style="{ width: percent + '%' }"></div>
    </div>
    <div class="grade-foot">
      <template v-if="grade.atMaxGrade">已达最高等级「{{ grade.maxLevelName || grade.levelName }}」</template>
      <template v-else>
        {{ compact ? `${formatScore(grade.totalScore)} / ${formatScore(grade.nextLevelScore)}` : `距下一等级还需 ${formatScore(grade.nextNeedScore)} 经验 · ${percent}%` }}
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  grade: { type: Object, default: null },
  compact: { type: Boolean, default: false },
})

const percent = computed(() => Math.min(100, Math.max(0, Number(props.grade?.progressPercent || 0))))
const formatScore = (value) => Number(value || 0).toLocaleString('zh-CN')
</script>

<style scoped>
.user-grade-progress {
  padding: 14px 16px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--bg-subtle);
}
.user-grade-compact { min-width: 150px; }
.grade-header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.grade-badge {
  padding: 1px 7px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-inverse);
  background: var(--brand);
}
.grade-name { font-size: 13px; font-weight: 500; color: var(--text-1); }
.grade-exp { margin-left: auto; font-size: 12px; color: var(--text-3); }
.grade-track { height: 6px; border-radius: 999px; background: var(--border); overflow: hidden; }
.grade-fill {
  height: 100%;
  border-radius: 999px;
  background: var(--brand);
  transition: width 0.35s ease;
}
.grade-foot { margin-top: 6px; font-size: 11px; color: var(--text-3); }
</style>
