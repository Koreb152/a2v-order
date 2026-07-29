<template>
  <PageContainer title="新建订单">
    <div class="form-card">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        label-position="right"
      >
        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="合同号" prop="contract">
              <el-input v-model="form.contract" placeholder="如 BB26AC01002" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="PO" prop="po">
              <el-input v-model="form.po" placeholder="如 A2V-2602" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="下单日" prop="orderDate">
              <el-date-picker
                v-model="form.orderDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="品类" prop="category">
              <el-select v-model="form.category" placeholder="选择品类" style="width:100%">
                <el-option v-for="c in CATEGORIES" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="地区" prop="region">
              <el-select v-model="form.region" placeholder="选择地区" style="width:100%">
                <el-option v-for="r in REGIONS" :key="r.value" :label="r.label" :value="r.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="数量">
              <el-input-number v-model="form.qty" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="工厂">
              <el-input v-model="form.factory" placeholder="工厂名称" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="业务员">
              <el-input v-model="form.rep" placeholder="业务员" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="客户PM">
              <el-input v-model="form.pm" placeholder="客户对接人" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="产品">
              <el-input v-model="form.product" placeholder="产品名称" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="CPA版本">
              <el-select v-model="form.cpaVersionId" placeholder="选择 CPA 版本" clearable style="width:100%">
                <el-option v-for="v in cpaVersions" :key="v.id" :label="v.name" :value="v.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="当前进展">
              <el-select v-model="form.currentMilestone" style="width:100%">
                <el-option
                  v-for="m in MILESTONES"
                  :key="m.idx"
                  :label="m.name"
                  :value="m.idx"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="船期">
              <el-date-picker
                v-model="form.shipDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="柜号">
              <el-input v-model="form.containerNo" placeholder="柜号" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="货代">
              <el-input v-model="form.forwarder" placeholder="货代名称" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="24">
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="备注信息" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-actions">
          <el-button @click="$router.push('/dashboard')">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            创建订单
          </el-button>
        </div>
      </el-form>
    </div>
  </PageContainer>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useOrdersStore } from '@/store/orders'
import { useCpaStore } from '@/store/cpa'
import { CATEGORIES, REGIONS, MILESTONES } from '@/utils/constants'
import PageContainer from '@/components/PageContainer.vue'

const router = useRouter()
const ordersStore = useOrdersStore()
const cpaStore = useCpaStore()
const cpaVersions = computed(() => cpaStore.versions || [])
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  contract: '',
  po: '',
  category: '',
  region: '',
  product: '',
  qty: null,
  factory: '',
  rep: '',
  pm: '',
  cpaVersionId: null,
  orderDate: '',
  currentMilestone: 0,
  shipDate: '',
  containerNo: '',
  forwarder: '',
  remark: ''
})

onMounted(() => {
  cpaStore.fetchVersions()
})

const rules = {
  contract: [{ required: true, message: '请输入合同号', trigger: 'blur' }],
  category: [{ required: true, message: '请选择品类', trigger: 'change' }],
  region: [{ required: true, message: '请选择地区', trigger: 'change' }],
  orderDate: [{ required: true, message: '请选择下单日', trigger: 'change' }]
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await ordersStore.createOrder({ ...form })
    router.push('/dashboard')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.form-card { background: #fff; border-radius: 10px; padding: 32px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.form-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px; padding-top: 20px; border-top: 1px solid #F1F5F9; }
</style>
