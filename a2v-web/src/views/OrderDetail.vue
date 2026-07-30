<template>
  <PageContainer :title="`订单详情 — ${order?.contract || ''}`" back>
    <!-- Loading -->
    <template v-if="!ordersStore.current">
      <el-skeleton :rows="12" animated />
    </template>

    <template v-else>
      <!-- Order Info -->
      <OrderBasicInfo ref="basicRef" :model-value="order" />
      <ShippingInfo ref="shippingRef" :model-value="order" />

      <!-- CPA Summary -->
      <div class="cpa-bar">
        <div class="cpa-item"><div class="cpa-label">当前进展</div><div class="cpa-val">{{ milestoneName }}</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">下一节点</div><div class="cpa-val">{{ order.nextMilestone || '-' }}</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">计划日期</div><div class="cpa-val">{{ order.nextPlanDate || '-' }}</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">距今</div><div class="cpa-val" :style="{ color: daysColor }">{{ order.daysRemaining != null ? order.daysRemaining + '天' : '-' }}</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">状态</div><div class="cpa-val" :style="{ color: statusColor }">{{ statusLabel }}</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">完成进度</div><div class="cpa-val">{{ progressPct }}%</div></div>
        <div class="cpa-sep">|</div>
        <div class="cpa-item"><div class="cpa-label">计划出货</div><div class="cpa-val">{{ order.planShipDate || '-' }}</div></div>
      </div>

      <!-- Checklist -->
      <div class="card">
        <div class="card-title">📝 跟单明细（29项）</div>
        <ChecklistTable
          :items="ordersStore.checklistItems"
          :order-region="order.region"
          :loading="ordersStore.checklistLoading"
          :editable="canEdit"
          @item-update="handleChecklistUpdate"
        />
      </div>

      <!-- Actions -->
      <div class="actions-bar">
        <div>
          <el-button type="primary" :loading="saving" @click="handleSaveAll" v-if="canEdit">💾 保存订单</el-button>
          <el-button @click="handleExportDetail">📥 导出跟单明细</el-button>
        </div>
        <el-button type="danger" @click="handleDelete" v-if="canEdit">🗑 删除订单</el-button>
      </div>
    </template>
  </PageContainer>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useOrdersStore } from '@/store/orders'
import { useAuthStore } from '@/store/auth'
import { downloadOrderDetail } from '@/api/export'
import { subscribe } from '@/utils/websocket'
import { ORDER_STATUS, MILESTONES } from '@/utils/constants'
import PageContainer from '@/components/PageContainer.vue'
import OrderBasicInfo from '@/components/OrderBasicInfo.vue'
import ShippingInfo from '@/components/ShippingInfo.vue'
import ChecklistTable from '@/components/ChecklistTable.vue'

const route = useRoute()
const router = useRouter()
const ordersStore = useOrdersStore()
const authStore = useAuthStore()

const basicRef = ref(null)
const shippingRef = ref(null)
const saving = ref(false)

const order = computed(() => ordersStore.current)
const canEdit = computed(() => authStore.userInfo && ['ADMIN', 'EDITOR'].includes(authStore.userInfo.role))

const milestoneName = computed(() => {
  if (!order.value) return '-'
  const m = MILESTONES.find(m => m.idx === order.value.currentMilestone)
  return m ? m.name : '-'
})

const daysColor = computed(() => {
  const d = order.value?.daysRemaining
  if (d == null) return '#999'
  if (d < 0) return '#EF4444'
  if (d <= 7) return '#F59E0B'
  return '#14B8A6'
})

const statusLabel = computed(() => {
  const s = order.value?.status
  return ORDER_STATUS[s] ? ORDER_STATUS[s].label : s || '-'
})

const statusColor = computed(() => {
  const s = order.value?.status
  return ORDER_STATUS[s] ? ORDER_STATUS[s].color : '#999'
})

const progressPct = computed(() => {
  if (!order.value?.progress) return 0
  return Math.round(order.value.progress * 100)
})

onMounted(async () => {
  try {
    await ordersStore.fetchDetail(route.params.id)
  } catch (e) {
    console.error('fetchDetail failed:', e)
    return
  }
  try {
    await ordersStore.fetchChecklist(route.params.id)
  } catch (e) {
    console.error('fetchChecklist failed:', e)
  }

  const id = route.params.id
  subscribe(`/topic/orders/${id}`, () => {
    ordersStore.fetchDetail(id)
  })
  subscribe(`/topic/orders/${id}/checklist`, () => {
    ordersStore.fetchChecklist(id)
  })
})

async function handleSaveAll() {
  saving.value = true
  try {
    const basic = basicRef.value?.getData()
    const shipping = shippingRef.value?.getData()
    await ordersStore.updateOrder(route.params.id, { ...basic, ...shipping })
    await ordersStore.fetchDetail(route.params.id)
  } finally {
    saving.value = false
  }
}

async function handleChecklistUpdate(itemNo, data) {
  try {
    await ordersStore.updateChecklistItem(route.params.id, itemNo, data)
    await ordersStore.fetchDetail(route.params.id)
  } catch (e) {
    console.error('更新明细失败:', e)
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确认删除该订单及其全部明细？', '警告', { type: 'warning' })
    await ordersStore.deleteOrder(route.params.id)
    router.push('/dashboard')
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

async function handleExportDetail() {
  try {
    const res = await downloadOrderDetail(route.params.id)
    const blob = res.data
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = `A2V跟单明细_${new Date().toISOString().slice(0, 10)}.xlsx`
    a.click()
    URL.revokeObjectURL(a.href)
  } catch (e) {
    console.error('导出明细失败:', e)
  }
}
</script>

<style scoped>
.cpa-bar {
  display: flex; gap: 16px; align-items: center; padding: 14px 20px;
  background: linear-gradient(135deg, #EEF2FF 0%, #EFF6FF 100%);
  border-radius: 8px; margin-bottom: 16px; flex-wrap: wrap;
}
.cpa-item { text-align: center; }
.cpa-label { font-size: 11px; color: #888; margin-bottom: 2px; }
.cpa-val { font-size: 15px; font-weight: 600; color: #1E3A5F; }
.cpa-sep { color: #D1D5DB; }
.card { background: #fff; border-radius: 10px; padding: 24px; margin-bottom: 16px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.card-title { font-size: 15px; font-weight: 700; color: #1E3A5F; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #E2E8F0; }
.actions-bar { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; }
</style>
