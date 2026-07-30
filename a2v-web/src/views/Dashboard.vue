<template>
  <div class="dashboard">
    <StatCards :stats="ordersStore.stats" />
    <SearchBar :filters="ordersStore.filters" @search="handleSearch" @export="handleExport" @imported="ordersStore.fetchList()" />
    <OrderTable
      :list="ordersStore.list"
      :loading="ordersStore.loading"
      @view="goDetail"
      @delete="handleDelete"
      @sort-change="handleSortChange"
    />
    <div class="pagination-wrap">
      <span>共 {{ ordersStore.total }} 条</span>
      <el-pagination
        v-model:current-page="ordersStore.page"
        v-model:page-size="ordersStore.pageSize"
        :total="ordersStore.total"
        :page-sizes="[10, 20, 50]"
        layout="sizes, prev, pager, next"
        small
        background
        @current-change="ordersStore.fetchList"
        @size-change="ordersStore.fetchList"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useOrdersStore } from '@/store/orders'
import { downloadAllOrders } from '@/api/export'
import { subscribe } from '@/utils/websocket'
import StatCards from '@/components/StatCards.vue'
import SearchBar from '@/components/SearchBar.vue'
import OrderTable from '@/components/OrderTable.vue'

const router = useRouter()
const ordersStore = useOrdersStore()

onMounted(() => {
  ordersStore.fetchList()

  subscribe('/topic/orders', () => {
    ordersStore.fetchList()
  })

  subscribe('/topic/import', (msg) => {
    ElMessage.success(`导入完成，共处理 ${msg.count} 条订单`)
    ordersStore.fetchList()
  })
})

function handleSearch(f) {
  Object.assign(ordersStore.filters, f)
  ordersStore.page = 1
  ordersStore.fetchList()
}

function handleSortChange({ prop, order }) {
  if (!order) {
    ordersStore.filters.sortBy = ''
  } else {
    const dir = order === 'ascending' ? 'Asc' : 'Desc'
    ordersStore.filters.sortBy = prop + dir
  }
  ordersStore.fetchList()
}

function goDetail(id) {
  router.push(`/order/${id}`)
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('确认删除该订单？', '提示', { type: 'warning' })
    await ordersStore.deleteOrder(id)
    await ordersStore.fetchList()
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

async function handleExport() {
  try {
    const res = await downloadAllOrders()
    const blob = res.data
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = `A2V生产进度_${new Date().toISOString().slice(0, 10)}.xlsx`
    a.click()
    URL.revokeObjectURL(a.href)
  } catch (e) {
    console.error('导出失败:', e)
  }
}
</script>

<style scoped>
.dashboard { max-width: 1600px; }
.pagination-wrap {
  display: flex; align-items: center; justify-content: flex-end; gap: 16px;
  margin-top: 16px; padding: 12px 20px; background: #fff; border-radius: 10px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.06); font-size: 13px; color: #666;
}
</style>
