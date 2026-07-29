<template>
  <PageContainer title="CPA 版本管理">
    <div class="card">
      <div class="toolbar">
        <el-button type="primary" @click="openDialog()">+ 新建 CPA 版本</el-button>
      </div>

      <el-table :data="store.versions" v-loading="store.loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="版本名称" min-width="160" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="默认" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault" type="success" size="small">默认</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" align="center">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row.id)" :disabled="row.isDefault">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Create/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="editId ? '编辑 CPA 版本' : '新建 CPA 版本'"
      width="700px"
      :close-on-click-modal="false"
      @opened="editId && loadMilestones()"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="版本名称" prop="name">
          <el-input v-model="form.name" placeholder="如 2026-Q3 Standard" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" placeholder="版本说明" />
        </el-form-item>
        <el-form-item label="默认版本">
          <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-divider content-position="left">里程碑偏移天数（8 个关键节点）</el-divider>
        <el-table :data="form.milestones" size="small" max-height="400">
          <el-table-column prop="idx" label="索引" width="60" />
          <el-table-column prop="name" label="节点名称" min-width="160" />
          <el-table-column prop="cpaEn" label="CPA 英文名" min-width="200" show-overflow-tooltip />
          <el-table-column label="偏移天数" width="140">
            <template #default="{ row, $index }">
              <el-input-number v-model="form.milestones[$index].offsetDays" :min="0" size="small" controls-position="right" />
            </template>
          </el-table-column>
        </el-table>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </PageContainer>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { useCpaStore } from '@/store/cpa'
import PageContainer from '@/components/PageContainer.vue'

const store = useCpaStore()

const DEFAULT_MILESTONES = [
  { idx: 1, name: '下单 (PO 确认)', offsetDays: 0, cpaEn: 'A2V to Confirm PO with Supplier' },
  { idx: 2, name: '回签 PO / Buying Spec', offsetDays: 2, cpaEn: 'Supplier to Return Signed PO & Buying Spec' },
  { idx: 3, name: '产前样批准', offsetDays: 49, cpaEn: 'PP Sample Approval' },
  { idx: 4, name: 'ATP', offsetDays: 51, cpaEn: 'Approval to Production' },
  { idx: 5, name: '产中样批准', offsetDays: 105, cpaEn: 'Production Sample Approval' },
  { idx: 6, name: '尾期验货 FRI', offsetDays: 108, cpaEn: 'Final Random Inspection' },
  { idx: 7, name: 'ATS', offsetDays: 111, cpaEn: 'Approval To Ship' },
  { idx: 8, name: '出货 Handover', offsetDays: 113, cpaEn: 'Handover' }
]

const dialogVisible = ref(false)
const editId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '',
  description: '',
  isDefault: 0,
  milestones: []
})

const rules = {
  name: [{ required: true, message: '请输入版本名称', trigger: 'blur' }]
}

onMounted(() => {
  store.fetchVersions()
})

async function loadMilestones() {
  try {
    const version = await store.fetchVersion(editId.value)
    if (version && version.milestones) {
      form.milestones = version.milestones.map(m => ({ ...m }))
    }
  } catch (e) {
    console.error('加载里程碑失败:', e)
  }
}

function openDialog(row) {
  editId.value = row ? row.id : null
  if (row) {
    form.name = row.name
    form.description = row.description
    form.isDefault = row.isDefault
    form.milestones = []
  } else {
    form.name = ''
    form.description = ''
    form.isDefault = 0
    form.milestones = DEFAULT_MILESTONES.map(m => ({ ...m }))
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await store.saveVersion({ ...form, id: editId.value })
    dialogVisible.value = false
  } finally {
    saving.value = false
  }
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('删除该版本后，关联订单将移至默认版本。确认删除？', '警告', { type: 'warning' })
    await store.deleteVersion(id)
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}
</script>

<style scoped>
.card { background: #fff; border-radius: 10px; padding: 24px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.toolbar { margin-bottom: 16px; }
</style>
