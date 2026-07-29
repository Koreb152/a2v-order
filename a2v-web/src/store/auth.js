import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import router from '@/router'
import * as authApi from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(null)
  const userInfo = ref(null)

  const isLoggedIn = computed(() => !!token.value)

  async function initFromStorage() {
    const saved = localStorage.getItem('token')
    const info = localStorage.getItem('userInfo')
    if (saved) {
      token.value = saved
    }
    if (info) {
      try { userInfo.value = JSON.parse(info) } catch { /* corrupted localStorage, ignore */ }
    }
    if (token.value) {
      try {
        await fetchUserInfo()
      } catch (e) {
        console.error('获取用户信息失败:', e)
        token.value = null
        userInfo.value = null
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
      }
    }
  }

  async function login(username, password) {
    const data = await authApi.login(username, password)
    token.value = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify(data.userInfo))
    router.push(router.currentRoute.value.query.redirect || '/dashboard')
  }

  function logout() {
    token.value = null
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    router.push('/login')
  }

  async function fetchUserInfo() {
    const data = await authApi.getCurrentUser()
    userInfo.value = data
    localStorage.setItem('userInfo', JSON.stringify(data))
  }

  return { token, userInfo, isLoggedIn, initFromStorage, login, logout, fetchUserInfo }
})
