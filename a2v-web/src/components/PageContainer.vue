<template>
  <div class="page-container">
    <div class="page-header">
      <el-button v-if="back" link @click="$router.back()">
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <h2 class="page-title">{{ title }}</h2>
    </div>
    <slot />
  </div>
</template>

<script setup>
import { ArrowLeft } from '@element-plus/icons-vue'

defineProps({
  title: { type: String, required: true },
  back: { type: Boolean, default: false }
})
</script>

<style scoped>
.page-container { max-width: 1400px; }
.page-header { display: flex; align-items: center; gap: 8px; margin-bottom: 20px; }
.page-title { font-size: 20px; font-weight: 700; color: #1E3A5F; }
</style>
