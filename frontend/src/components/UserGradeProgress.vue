<template>
  <div v-if="grade" class="user-grade-progress">
    <div class="grade-header">
      <span class="grade-badge">{{ grade.levelCode || `L${grade.levelId}` }}</span>
      <span class="grade-name">{{ grade.levelName || '—' }}</span>
      <span class="grade-exp">累计经验 {{ formatScore(grade.totalScore) }}</span>
    </div>
    <div class="grade-track">
      <div class="grade-fill" :style="{ width: percent + '%' }"></div>
    </div>
    <div class="grade-foot">
      <template v-if="grade.atMaxGrade">已达最高等级「{{ grade.maxLevelName || grade.levelName }}」</template>
      <template v-else>
        距下一等级还需 {{ formatScore(grade.nextNeedScore) }} 经验 · {{ percent }}%
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  grade: { type: Object, default: null },
})

const percent = computed(() => Math.min(100, Math.max(0, Number(props.grade?.progressPercent || 0))))
const formatScore = (value) => Number(value || 0).toLocaleString('zh-CN')
</script>

<style scoped>
.user-grade-progress {
  padding: 14px 16px;
  border: 1px solid var(--line-color, #e5e7eb);
  border-radius: 8px;
  background: var(--board-bg-color, rgba(127, 127, 127, 0.03));
}
.grade-header { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.grade-badge {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
  color: #fff;
  background: var(--primary-color, #409eff);
}
.grade-name { font-size: 0.95rem; font-weight: 600; }
.grade-exp { margin-left: auto; font-size: 0.8rem; opacity: 0.65; }
.grade-track { height: 7px; border-radius: 999px; background: var(--line-color, #e5e7eb); overflow: hidden; }
.grade-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, var(--primary-color, #409eff), #7c9ef8);
  transition: width 0.35s ease;
}
.grade-foot { margin-top: 8px; font-size: 0.78rem; opacity: 0.65; }
</style>
