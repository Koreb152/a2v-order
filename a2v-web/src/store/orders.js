import { defineStore } from 'pinia'
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import * as ordersApi from '@/api/orders'
import * as checklistApi from '@/api/checklist'

export const useOrdersStore = defineStore('orders', () => {
  const list = ref([])
  const stats = ref({})
  const total = ref(0)
  const page = ref(1)
  const pageSize = ref(10)
  const current = ref(null)
  const checklistItems = ref([])
  const loading = ref(false)
  const checklistLoading = ref(false)

  const filters = reactive({
    status: '',
    keyword: '',
    category: '',
    region: '',
    rep: '',
    sortBy: ''
  })

  async function fetchList() {
    loading.value = true
    try {
      const data = await ordersApi.getOrders({
        page: page.value,
        pageSize: pageSize.value,
        ...filters
      })
      stats.value = data.stats || {}
      list.value = data.list || []
      total.value = data.total || 0
    } catch {
      list.value = []
    } finally {
      loading.value = false
    }
  }

  async function fetchDetail(id) {
    const data = await ordersApi.getOrderById(id)
    current.value = data
    return data
  }

  async function fetchChecklist(orderId) {
    checklistLoading.value = true
    try {
      checklistItems.value = await checklistApi.getChecklist(orderId)
    } catch (e) {
      console.error('fetchChecklist error:', e)
      checklistItems.value = []
    } finally {
      checklistLoading.value = false
    }
  }

  async function createOrder(data) {
    await ordersApi.createOrder(data)
    ElMessage.success('订单创建成功')
  }

  async function updateOrder(id, data) {
    await ordersApi.updateOrder(id, data)
    ElMessage.success('订单更新成功')
  }

  async function updateChecklistItem(orderId, itemNo, data) {
    await checklistApi.updateChecklistItem(orderId, itemNo, data)
  }

  async function deleteOrder(id) {
    await ordersApi.deleteOrder(id)
    ElMessage.success('订单已删除')
  }

  return {
    list, stats, total, page, pageSize, current, checklistItems,
    loading, checklistLoading, filters,
    fetchList, fetchDetail, fetchChecklist,
    createOrder, updateOrder, updateChecklistItem, deleteOrder
  }
})
