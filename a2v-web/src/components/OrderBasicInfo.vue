<template>
  <div class="card">
    <div class="card-title">📋 订单信息</div>
    <el-form label-width="80px" label-position="right">
      <el-row :gutter="24">
        <el-col :span="6">
          <el-form-item label="合同号"><el-input v-model="local.contract" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="PO"><el-input v-model="local.po" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="品类">
            <el-select v-model="local.category" style="width:100%">
              <el-option v-for="c in CATEGORIES" :key="c.value" :label="c.label" :value="c.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="地区">
            <el-select v-model="local.region" style="width:100%">
              <el-option v-for="r in REGIONS" :key="r.value" :label="r.label" :value="r.value" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="24">
        <el-col :span="6">
          <el-form-item label="工厂"><el-input v-model="local.factory" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="业务员"><el-input v-model="local.rep" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="数量"><el-input-number v-model="local.qty" :min="0" style="width:100%" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="下单日">
            <el-date-picker v-model="local.orderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="24">
        <el-col :span="6">
          <el-form-item label="客户PM"><el-input v-model="local.pm" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="产品"><el-input v-model="local.product" /></el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="CPA版本">
            <el-select v-model="local.cpaVersionId" placeholder="选择 CPA 版本" clearable style="width:100%">
              <el-option v-for="v in cpaVersions" :key="v.id" :label="v.name" :value="v.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="当前进展">
            <el-select v-model="local.currentMilestone" style="width:100%">
              <el-option v-for="m in MILESTONES" :key="m.idx" :label="m.name" :value="m.idx" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="备注">
        <el-input v-model="local.remark" type="textarea" :rows="2" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, watch, computed, onMounted } from 'vue'
import { useCpaStore } from '@/store/cpa'
import { CATEGORIES, REGIONS, MILESTONES } from '@/utils/constants'

const cpaStore = useCpaStore()
const cpaVersions = computed(() => cpaStore.versions || [])

const props = defineProps({ modelValue: { type: Object, default: () => ({}) } })
const emit = defineEmits(['save'])

const local = reactive({ ...props.modelValue })

onMounted(() => {
  cpaStore.fetchVersions()
})

watch(() => props.modelValue, v => {
  if (v) Object.assign(local, v)
}, { deep: true })

function getData() {
  const d = { ...local }
  if (d.orderDate && typeof d.orderDate === 'string') d.orderDate = d.orderDate.slice(0, 10)
  if (d.shipDate && typeof d.shipDate === 'string') d.shipDate = d.shipDate.slice(0, 10)
  return d
}

defineExpose({ getData })
</script>

<style scoped>
.card { background: #fff; border-radius: 10px; padding: 24px; margin-bottom: 16px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.card-title { font-size: 15px; font-weight: 700; color: #1E3A5F; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #E2E8F0; }
</style>
