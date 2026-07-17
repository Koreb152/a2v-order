<template>
  <el-tag :type="tagType" size="small" disable-transitions>
    {{ label }}
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS } from '@/utils/constants'

const props = defineProps({ status: { type: String, default: 'NOT_STARTED' } })

const config = computed(() => ORDER_STATUS[props.status] || ORDER_STATUS.NOT_STARTED)
const label = computed(() => config.value.label)
const tagType = computed(() => {
  const map = { RUNNING: 'success', URGENT: 'warning', DELAYED: 'danger', COMPLETED: 'info', NOT_STARTED: '' }
  return map[props.status] || 'info'
})
</script>
