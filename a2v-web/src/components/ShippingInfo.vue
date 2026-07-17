<template>
  <div class="card">
    <div class="card-title">🚢 出运信息</div>
    <el-row :gutter="24">
      <el-col :span="6">
        <el-form-item label="船期">
          <el-date-picker v-model="local.shipDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
      </el-col>
      <el-col :span="6">
        <el-form-item label="柜号"><el-input v-model="local.containerNo" /></el-form-item>
      </el-col>
      <el-col :span="6">
        <el-form-item label="货代"><el-input v-model="local.forwarder" /></el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { reactive, watch } from 'vue'

const props = defineProps({ modelValue: { type: Object, default: () => ({}) } })
const local = reactive({ ...props.modelValue })

watch(() => props.modelValue, v => {
  if (v) Object.assign(local, v)
}, { deep: true })

function getData() {
  const d = { ...local }
  if (d.shipDate && typeof d.shipDate === 'string') d.shipDate = d.shipDate.slice(0, 10)
  return d
}

defineExpose({ getData })
</script>

<style scoped>
.card { background: #fff; border-radius: 10px; padding: 24px; margin-bottom: 16px; box-shadow: 0 1px 3px rgba(0,0,0,0.06); }
.card-title { font-size: 15px; font-weight: 700; color: #1E3A5F; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #E2E8F0; }
</style>
