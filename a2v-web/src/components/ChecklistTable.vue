<template>
  <div v-loading="loading">
    <div v-for="stage in groupedStages" :key="stage.stageOrder" class="stage-section">
      <div class="stage-header" :style="{ background: stage.stageColor }">
        <span class="stage-name">{{ stage.stageName }}</span>
        <span class="stage-progress">{{ stage.completedCount }}/{{ stage.applicableCount }} 项完成</span>
      </div>
      <el-table :data="stage.items" size="small" border stripe style="width:100%">
        <el-table-column prop="itemNo" label="序号" width="60" align="center" />
        <el-table-column prop="milestone" label="里程碑/事项" min-width="240" show-overflow-tooltip />
        <el-table-column prop="cpaEn" label="CPA官方节点" width="200" show-overflow-tooltip />
        <el-table-column prop="owner" label="责任人" width="120" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-select
              :model-value="row.status"
              size="small"
              style="width:100%"
              :disabled="!editable"
              @change="v => handleChange(row, 'status', v)"
            >
              <el-option v-for="(cfg, key) in CHECKLIST_STATUS" :key="key" :label="cfg.label" :value="key" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="实际完成" width="150">
          <template #default="{ row }">
            <el-date-picker
              :model-value="row.actualDate"
              type="date"
              size="small"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              :disabled="!editable"
              @update:model-value="v => handleChange(row, 'actualDate', v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="150">
          <template #default="{ row }">
            <el-input
              :model-value="row.remark || ''"
              size="small"
              placeholder="备注"
              :disabled="!editable"
              @blur="e => handleChange(row, 'remark', e.target.value)"
            />
          </template>
        </el-table-column>
        <el-table-column label="红线" width="70" align="center">
          <template #default="{ row }">
            <el-tooltip v-if="row.redline" :content="row.redline" placement="top">
              <span class="redline-badge">红线</span>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { CHECKLIST_STATUS } from '@/utils/constants'

const props = defineProps({
  items: { type: Array, default: () => [] },
  orderRegion: { type: String, default: 'US' },
  loading: { type: Boolean, default: false },
  editable: { type: Boolean, default: true }
})

const emit = defineEmits(['item-update'])

const filteredItems = computed(() =>
  props.items.filter(item => !(item.usOnly === 1 && props.orderRegion !== 'US'))
)

const groupedStages = computed(() => {
  const map = new Map()
  filteredItems.value.forEach(item => {
    const key = item.stageOrder
    if (!map.has(key)) {
      map.set(key, {
        stageOrder: key,
        stageName: item.stage,
        stageColor: item.stageColor,
        items: [],
        completedCount: 0,
        applicableCount: 0
      })
    }
    const g = map.get(key)
    g.items.push(item)
    if (item.status === 'COMPLETED') g.completedCount++
    if (item.status !== 'NOT_APPLICABLE') g.applicableCount++
  })
  return [...map.values()].sort((a, b) => a.stageOrder - b.stageOrder)
})

function handleChange(row, field, value) {
  row[field] = value
  emit('item-update', row.itemNo, {
    status: row.status,
    actualDate: row.actualDate,
    remark: row.remark
  })
}
</script>

<style scoped>
.stage-section { margin-bottom: 16px; border-radius: 8px; overflow: hidden; }
.stage-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 20px; color: #fff; font-weight: 600;
}
.stage-name { font-size: 14px; }
.stage-progress { font-size: 12px; opacity: 0.85; }
.redline-badge {
  display: inline-block; background: #FEE2E2; color: #DC2626;
  padding: 1px 8px; border-radius: 4px; font-size: 11px; font-weight: 600; cursor: help;
}
</style>
