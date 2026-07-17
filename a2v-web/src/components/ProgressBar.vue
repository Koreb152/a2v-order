<template>
  <div class="progress-wrap">
    <el-progress
      :percentage="pct"
      :stroke-width="8"
      :color="color"
      :show-text="false"
    />
    <span class="progress-text">{{ pct }}%</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS } from '@/utils/constants'

const props = defineProps({
  progress: { type: Number, default: 0 },
  status: { type: String, default: 'NOT_STARTED' }
})

const pct = computed(() => {
  if (!props.progress) return 0
  return Math.round(props.progress * 100)
})

const color = computed(() => {
  const cfg = ORDER_STATUS[props.status]
  return cfg ? cfg.color : '#9CA3AF'
})
</script>

<style scoped>
.progress-wrap { display: flex; align-items: center; gap: 8px; min-width: 100px; }
.progress-text { font-size: 12px; color: #999; white-space: nowrap; }
</style>
