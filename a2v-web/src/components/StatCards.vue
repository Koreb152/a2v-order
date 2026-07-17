<template>
  <div class="stats-grid">
    <div class="stat-card" v-for="card in cards" :key="card.key">
      <div class="stat-icon" :style="{ background: card.bg, color: card.color }">{{ card.icon }}</div>
      <div class="stat-info">
        <div class="stat-count" :style="{ color: card.color }">{{ card.value }}</div>
        <div class="stat-label">{{ card.label }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ stats: { type: Object, default: () => ({}) } })

const cards = computed(() => [
  { key: 'total',     icon: '📋', label: '全部订单',   value: props.stats.total || 0,     bg: '#EFF6FF', color: '#3B82F6' },
  { key: 'running',   icon: '✅', label: '正常推进',   value: props.stats.running || 0,   bg: '#D1FAE5', color: '#14B8A6' },
  { key: 'urgent',    icon: '⚠️', label: '临近交期',   value: props.stats.urgent || 0,    bg: '#FEF3C7', color: '#F59E0B' },
  { key: 'delayed',   icon: '🚨', label: '已延误',     value: props.stats.delayed || 0,   bg: '#FEE2E2', color: '#EF4444' },
  { key: 'completed', icon: '🏁', label: '已完成',     value: props.stats.completed || 0, bg: '#F1F5F9', color: '#64748B' }
])
</script>

<style scoped>
.stats-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card {
  background: #fff; border-radius: 10px; padding: 20px; box-shadow: 0 1px 3px rgba(0,0,0,0.06);
  display: flex; align-items: center; gap: 16px; cursor: pointer; transition: transform 0.2s, box-shadow 0.2s;
}
.stat-card:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.1); }
.stat-icon {
  width: 48px; height: 48px; border-radius: 12px; display: flex;
  align-items: center; justify-content: center; font-size: 22px;
}
.stat-count { font-size: 28px; font-weight: 700; line-height: 1; }
.stat-label { font-size: 13px; color: #999; margin-top: 6px; }
</style>
