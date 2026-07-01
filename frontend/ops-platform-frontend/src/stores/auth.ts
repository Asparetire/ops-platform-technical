import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'
import { getToken, setToken, removeToken } from '@/utils/auth'

export interface Profile {
  userId: number
  username: string
  realName: string
  roles: string[]
  permissions: string[]
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getToken())
  const profile = ref<Profile | null>(null)

  const isLoggedIn = computed(() => !!token.value)
  const roles = computed(() => profile.value?.roles ?? [])
  const permissions = computed(() => profile.value?.permissions ?? [])

  async function login(username: string, password: string) {
    const data: any = await request.post('/api/auth/login', { username, password })
    token.value = data.token
    setToken(data.token)
    await fetchProfile()
    return data
  }

  async function fetchProfile() {
    const data: any = await request.get('/api/auth/profile')
    profile.value = {
      userId: data.userId,
      username: data.username,
      realName: data.realName,
      roles: data.roles ?? [],
      permissions: data.permissions ?? []
    }
    return data
  }

  function logout() {
    request.post('/api/auth/logout').catch(() => {})
    token.value = null
    profile.value = null
    removeToken()
  }

  function hasPermission(code: string): boolean {
    if (roles.value.includes('ADMIN')) return true
    return permissions.value.includes(code)
  }

  return { token, profile, isLoggedIn, roles, permissions, login, fetchProfile, logout, hasPermission }
})
