import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as cpaApi from '@/api/cpa'

export const useCpaStore = defineStore('cpa', () => {
  const versions = ref([])
  const current = ref(null)
  const loading = ref(false)

  async function fetchVersions() {
    loading.value = true
    try {
      const data = await cpaApi.getCpaVersions()
      versions.value = Array.isArray(data) ? data : []
    } catch (e) {
      console.error('fetchVersions error:', e)
      versions.value = []
    } finally {
      loading.value = false
    }
  }

  async function fetchVersion(id) {
    const data = await cpaApi.getCpaVersion(id)
    current.value = data
    return current.value
  }

  async function saveVersion(data) {
    if (data.id) {
      await cpaApi.updateCpaVersion(data.id, data)
      ElMessage.success('CPA 版本已更新（已触发关联订单重算）')
    } else {
      await cpaApi.createCpaVersion(data)
      ElMessage.success('CPA 版本已创建')
    }
    await fetchVersions()
  }

  async function deleteVersion(id) {
    await cpaApi.deleteCpaVersion(id)
    ElMessage.success('CPA 版本已删除')
    await fetchVersions()
  }

  async function recalculate(id) {
    await cpaApi.recalculateCpaVersion(id)
    ElMessage.success('重算完成')
  }

  return { versions, current, loading,
    fetchVersions, fetchVersion, saveVersion, deleteVersion, recalculate }
})
