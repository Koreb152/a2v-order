<template>
  <div class="table-card">
    <el-table
      :data="list"
      v-loading="loading"
      stripe
      size="small"
      @sort-change="handleSortChange"
      style="width: 100%;"
    >
      <el-table-column type="index" label="#" width="50" />
      <el-table-column prop="contract" label="合同号" width="160" fixed sortable="custom" />
      <el-table-column prop="po" label="PO" width="140" />
      <el-table-column prop="category" label="品类" width="80" />
      <el-table-column prop="region" label="地区" width="100" />
      <el-table-column prop="qty" label="数量" width="70" align="right" />
      <el-table-column prop="factory" label="工厂" width="140" />
      <el-table-column prop="rep" label="业务员" width="80" />
      <el-table-column prop="orderDate" label="下单日" width="110" sortable="custom" />
      <el-table-column label="完成进度" width="130">
        <template #default="{ row }">
          <ProgressBar :progress="row.progress" :status="row.status" />
        </template>
      </el-table-column>
      <el-table-column prop="nextMilestone" label="下一关键节点" width="150" />
      <el-table-column prop="nextPlanDate" label="下一节点计划日" width="130" />
      <el-table-column label="距今(天)" width="90" align="center">
        <template #default="{ row }">
          <span :style="{ color: daysColor(row.daysRemaining), fontWeight: 600 }">
            {{ row.daysRemaining != null ? row.daysRemaining : '-' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <StatusTag :status="row.status" />
        </template>
      </el-table-column>
      <el-table-column prop="planShipDate" label="计划出货日" width="120" />
      <el-table-column prop="shipDate" label="船期" width="110" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="$emit('view', row.id)">详情</el-button>
          <el-button link type="danger" size="small" @click="$emit('delete', row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import ProgressBar from './ProgressBar.vue'
import StatusTag from './StatusTag.vue'

defineProps({
  list: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['view', 'delete', 'sort-change'])

function handleSortChange({ prop, order }) {
  emit('sort-change', { prop, order })
}

function daysColor(days) {
  if (days == null) return '#999'
  if (days < 0) return '#EF4444'
  if (days <= 7) return '#F59E0B'
  return '#14B8A6'
}
</script>

<style scoped>
.table-card { background: #fff; border-radius: 10px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); overflow: hidden; }
</style>
