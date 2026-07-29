<template>
  <div class="sidebar">
    <div class="sidebar-logo">
      <h1>A2V 订单统筹工作台</h1>
      <p>Export Order CPA Tracker</p>
    </div>
    <el-menu
      :default-active="activeMenu"
      router
      background-color="#1E3A5F"
      text-color="rgba(255,255,255,0.7)"
      active-text-color="#fff"
      style="border-right: none;"
    >
      <el-menu-item index="/dashboard">
        <el-icon><DataBoard /></el-icon>
        <span>台账看板</span>
      </el-menu-item>
      <el-menu-item index="/order/new" v-if="canEdit">
        <el-icon><Plus /></el-icon>
        <span>新建订单</span>
      </el-menu-item>
      <el-menu-item index="/settings/cpa-versions" v-if="canEdit" style="margin-top:12px;">
        <el-icon><Setting /></el-icon>
        <span>CPA 版本管理</span>
      </el-menu-item>
      <el-menu-item index="/settings/users" v-if="canEdit">
        <el-icon><User /></el-icon>
        <span>用户管理</span>
      </el-menu-item>
    </el-menu>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import { DataBoard, Plus, Setting, User } from '@element-plus/icons-vue'

const route = useRoute()
const authStore = useAuthStore()

const activeMenu = computed(() => route.path)
const canEdit = computed(() =>
  authStore.userInfo && ['ADMIN', 'EDITOR'].includes(authStore.userInfo.role)
)
</script>

<style scoped>
.sidebar { height: 100%; display: flex; flex-direction: column; }
.sidebar-logo { padding: 20px; text-align: center; border-bottom: 1px solid rgba(255,255,255,0.1); }
.sidebar-logo h1 { font-size: 16px; font-weight: 700; color: #fff; letter-spacing: 1px; margin: 0; }
.sidebar-logo p { font-size: 11px; color: rgba(255,255,255,0.5); margin: 4px 0 0; }
.sidebar .el-menu { flex: 1; }
.sidebar .el-menu-item { font-size: 14px; }
.sidebar .el-menu-item.is-active { background: rgba(255,255,255,0.12) !important; border-left: 3px solid #3B82F6; }
</style>
