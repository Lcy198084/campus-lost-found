import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchMe, login as apiLogin, register as apiRegister, updateProfile as apiUpdateProfile } from '../api/auth'
import { ApiError, TOKEN_KEY, USER_KEY } from '../api/http'
import type { LoginPayload, LoginResponse, RegisterPayload, UserView } from '../api/types'

function readStoredUser(): UserView | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as UserView
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) ?? '')
  const user = ref<UserView | null>(readStoredUser())

  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => user.value?.role === 'ADMIN')
  const displayName = computed(() => user.value?.nickname || user.value?.username || '')
  const avatarText = computed(() => displayName.value.slice(0, 1) || '用')

  function setSession(res: LoginResponse) {
    token.value = res.token
    user.value = res.user
    localStorage.setItem(TOKEN_KEY, res.token)
    localStorage.setItem(USER_KEY, JSON.stringify(res.user))
  }

  async function login(payload: LoginPayload) {
    const res = await apiLogin(payload)
    setSession(res)
    return res
  }

  async function register(payload: RegisterPayload) {
    return apiRegister(payload)
  }

  async function loadMe() {
    if (!token.value) {
      return
    }
    try {
      const me = await fetchMe()
      user.value = me
      localStorage.setItem(USER_KEY, JSON.stringify(me))
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        logoutLocal()
      }
    }
  }

  function logoutLocal() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  async function updateProfile(payload: { nickname?: string; phone?: string }) {
    const me = await apiUpdateProfile(payload)
    user.value = me
    localStorage.setItem(USER_KEY, JSON.stringify(me))
    return me
  }

  return {
    token,
    user,
    isLoggedIn,
    isAdmin,
    displayName,
    avatarText,
    login,
    register,
    loadMe,
    logoutLocal,
    updateProfile,
  }
})
