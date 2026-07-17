import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as milestonesApi from '@/api/milestones'

export const useMilestonesStore = defineStore('milestones', () => {
  const milestones = ref([])
  const loading = ref(false)

  async function fetchMilestones() {
    loading.value = true
    try {
      milestones.value = await milestonesApi.getMilestones()
    } finally {
      loading.value = false
    }
  }

  async function updateMilestone(id, offsetDays) {
    await milestonesApi.updateMilestone(id, offsetDays)
    ElMessage.success('偏移天数已更新')
    await fetchMilestones()
  }

  async function recalculate() {
    try {
      await ElMessageBox.confirm('重算将更新所有订单的 CPA 派生字段，确认继续？', '提示', { type: 'warning' })
      await milestonesApi.recalculate()
      ElMessage.success('全量重算完成')
      await fetchMilestones()
    } catch {}
  }

  return { milestones, loading, fetchMilestones, updateMilestone, recalculate }
})
