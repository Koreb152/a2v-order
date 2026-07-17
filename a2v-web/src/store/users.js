import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as usersApi from '@/api/users'

export const useUsersStore = defineStore('users', () => {
  const users = ref([])
  const total = ref(0)
  const page = ref(1)
  const pageSize = ref(10)
  const loading = ref(false)

  async function fetchUsers() {
    loading.value = true
    try {
      const data = await usersApi.getUsers(page.value, pageSize.value)
      users.value = data.records || []
      total.value = data.total || 0
    } finally {
      loading.value = false
    }
  }

  async function createUser(form) {
    await usersApi.createUser(form)
    ElMessage.success('用户创建成功')
    await fetchUsers()
  }

  async function updateUser(id, form) {
    await usersApi.updateUser(id, form)
    ElMessage.success('用户更新成功')
    await fetchUsers()
  }

  async function deleteUser(id) {
    await usersApi.deleteUser(id)
    ElMessage.success('用户已删除')
    await fetchUsers()
  }

  return { users, total, page, pageSize, loading, fetchUsers, createUser, updateUser, deleteUser }
})
