<template>
  <div class="search-bar">
    <el-input
      v-model="local.keyword"
      placeholder="搜索合同号 / PO / 工厂 / 业务员"
      clearable
      style="width: 240px;"
      @input="debounceSearch"
      @clear="emitSearch"
    />
    <el-select v-model="local.status" placeholder="全部状态" clearable style="width: 130px;" @change="emitSearch">
      <el-option label="正常推进" value="RUNNING" />
      <el-option label="临近交期" value="URGENT" />
      <el-option label="已延误" value="DELAYED" />
      <el-option label="已完成" value="COMPLETED" />
    </el-select>
    <el-select v-model="local.category" placeholder="全部品类" clearable style="width: 110px;" @change="emitSearch">
      <el-option v-for="c in CATEGORIES" :key="c.value" :label="c.label" :value="c.value" />
    </el-select>
    <el-select v-model="local.region" placeholder="全部地区" clearable style="width: 110px;" @change="emitSearch">
      <el-option v-for="r in REGIONS" :key="r.value" :label="r.label" :value="r.value" />
    </el-select>
    <el-select v-model="local.rep" placeholder="业务员" clearable style="width: 110px;" @change="emitSearch">
      <el-option label="小王" value="小王" />
      <el-option label="小李" value="小李" />
      <el-option label="小张" value="小张" />
    </el-select>
    <el-select v-model="local.sortBy" placeholder="排序" clearable style="width: 130px;" @change="emitSearch">
      <el-option label="紧急优先" value="urgency" />
      <el-option label="下单日↓" value="orderDateDesc" />
      <el-option label="下单日↑" value="orderDateAsc" />
      <el-option label="船期↓" value="shipDateDesc" />
    </el-select>
    <el-button @click="reset">重置</el-button>
    <el-button type="primary" @click="$emit('export')" style="margin-left: auto;">📥 导出 Excel</el-button>
    <el-button v-if="canImport" @click="triggerImport">📤 导入 Excel</el-button>
    <input ref="fileInput" type="file" accept=".xlsx,.xls" style="display:none" @change="handleFile" />
  </div>
</template>

<script setup>
import { reactive, ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { CATEGORIES, REGIONS } from '@/utils/constants'
import { useAuthStore } from '@/store/auth'
import { importExcel } from '@/api/export'

const props = defineProps({ filters: { type: Object, default: () => ({}) } })
const emit = defineEmits(['search', 'export', 'imported'])

const authStore = useAuthStore()
const canImport = computed(() => authStore.userInfo && ['ADMIN', 'EDITOR'].includes(authStore.userInfo.role))
const fileInput = ref(null)

const local = reactive({ ...props.filters })

let timer = null
function debounceSearch() {
  clearTimeout(timer)
  timer = setTimeout(emitSearch, 300)
}

function emitSearch() {
  emit('search', { ...local })
}

function reset() {
  local.status = ''
  local.keyword = ''
  local.category = ''
  local.region = ''
  local.rep = ''
  local.sortBy = ''
  emitSearch()
}

function triggerImport() {
  fileInput.value.value = ''
  fileInput.value.click()
}

async function handleFile(e) {
  const file = e.target.files[0]
  if (!file) return
  try {
    const msg = await importExcel(file)
    ElMessage.success(msg)
    emit('imported')
  } catch {}
}
</script>

<style scoped>
.search-bar {
  background: #fff; border-radius: 10px; padding: 16px 20px; margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.06);
  display: flex; align-items: center; gap: 12px; flex-wrap: wrap;
}
</style>
