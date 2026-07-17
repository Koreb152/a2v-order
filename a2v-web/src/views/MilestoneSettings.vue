<template>
  <PageContainer title="CPA节点参数设置">
    <div class="card">
      <el-table :data="store.milestones" v-loading="store.loading" stripe>
        <el-table-column prop="idx" label="序号" width="70" align="center" />
        <el-table-column prop="name" label="节点名称" />
        <el-table-column prop="cpaEn" label="CPA英文" />
        <el-table-column label="偏移天数" width="180" align="center">
          <template #default="{ row }">
            <el-input-number
              :model-value="row.offsetDays"
              @update:model-value="val => handleUpdate(row.id, val)"
              :min="-365"
              :max="365"
              size="small"
              controls-position="right"
            />
          </template>
        </el-table-column>
      </el-table>

      <div class="recalc-bar">
        <el-button type="warning" @click="store.recalculate">
          触发全量重算
        </el-button>
        <span class="recalc-hint">修改偏移天数后会自动保存。重算将更新所有订单的CPA派生字段。</span>
      </div>
    </div>
  </PageContainer>
</template>

<script setup>
import { onMounted } from 'vue'
import { useMilestonesStore } from '@/store/milestones'
import PageContainer from '@/components/PageContainer.vue'

const store = useMilestonesStore()

onMounted(() => {
  store.fetchMilestones()
})

function handleUpdate(id, val) {
  if (val != null) store.updateMilestone(id, val)
}
</script>

<style scoped>
.card { background: #fff; border-radius: 10px; padding: 24px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.recalc-bar { margin-top: 20px; padding-top: 16px; border-top: 1px solid #F1F5F9; display: flex; align-items: center; gap: 12px; }
.recalc-hint { font-size: 12px; color: #999; }
</style>
