<template>
  <div class="app-layout">
    <el-container>
      <el-aside width="220px">
        <NavSidebar />
      </el-aside>
      <el-container>
        <el-header height="56px" class="app-header">
          <span class="header-title">{{ route.meta.title || 'A2V 订单统筹工作台' }}</span>
          <div class="header-right">
            <span class="user-name">{{ authStore.userInfo?.realName }}</span>
            <el-tag size="small" type="info">{{ authStore.userInfo?.role }}</el-tag>
            <el-button size="small" @click="authStore.logout">退出登录</el-button>
          </div>
        </el-header>
        <el-main class="app-main">
          <slot />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import NavSidebar from './NavSidebar.vue'

const route = useRoute()
const authStore = useAuthStore()
</script>

<style scoped>
.app-layout { height: 100vh; }
.app-layout .el-container { height: 100%; }
.app-header {
  background: #fff; display: flex; align-items: center; justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06); padding: 0 24px;
}
.header-title { font-size: 18px; font-weight: 600; color: #1E3A5F; }
.header-right { display: flex; align-items: center; gap: 12px; }
.user-name { font-size: 14px; color: #333; }
.app-main { background: #F0F2F5; padding: 24px; overflow-y: auto; }
</style>
