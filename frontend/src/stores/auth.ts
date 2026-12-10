import { defineStore } from 'pinia'
import { reactive } from 'vue'
import { authApi } from '@/api/auth'
import type { PortalKey } from '@/utils/request'

interface PortalSession {
  token: string
  user: any | null
  shop: any | null
}

function loadSession(portal: PortalKey): PortalSession {
  const token = localStorage.getItem(`minishop_token_${portal}`) || ''
  let user = null
  let shop = null
  try {
    const rawUser = localStorage.getItem(`minishop_user_${portal}`)
    const rawShop = localStorage.getItem(`minishop_shop_${portal}`)
    user = rawUser ? JSON.parse(rawUser) : null
    shop = rawShop ? JSON.parse(rawShop) : null
  } catch {
    user = null
    shop = null
  }
  return { token, user, shop }
}

export const useAuthStore = defineStore('auth', () => {
  const sessions = reactive<Record<PortalKey, PortalSession>>({
    buyer: loadSession('buyer'),
    seller: loadSession('seller'),
    admin: loadSession('admin')
  })

  function setSession(portal: PortalKey, token: string, user: any, shop: any = null) {
    sessions[portal].token = token
    sessions[portal].user = user
    sessions[portal].shop = shop
    localStorage.setItem(`minishop_token_${portal}`, token)
    localStorage.setItem(`minishop_user_${portal}`, JSON.stringify(user))
    if (shop) {
      localStorage.setItem(`minishop_shop_${portal}`, JSON.stringify(shop))
    } else {
      localStorage.removeItem(`minishop_shop_${portal}`)
    }
  }

  function clearSession(portal: PortalKey) {
    sessions[portal].token = ''
    sessions[portal].user = null
    sessions[portal].shop = null
    localStorage.removeItem(`minishop_token_${portal}`)
    localStorage.removeItem(`minishop_user_${portal}`)
    localStorage.removeItem(`minishop_shop_${portal}`)
  }

  async function login(portal: PortalKey, payload: { username: string; password: string; expectedRole?: string }) {
    const res = await authApi.login(payload, portal)
    setSession(portal, res.token, res.user, res.shop || null)
    return res
  }

  async function registerBuyer(payload: { username: string; password: string; nickname: string; phone?: string }) {
    const res = await authApi.register(payload)
    setSession('buyer', res.token, res.user, null)
    return res
  }

  async function refreshUser(portal: PortalKey) {
    if (!sessions[portal].token) return null
    try {
      const user = await authApi.me(portal)
      sessions[portal].user = user
      localStorage.setItem(`minishop_user_${portal}`, JSON.stringify(user))
      return user
    } catch {
      clearSession(portal)
      return null
    }
  }

  function isLoggedIn(portal: PortalKey): boolean {
    return Boolean(sessions[portal].token && sessions[portal].user)
  }

  return {
    sessions,
    setSession,
    clearSession,
    login,
    registerBuyer,
    refreshUser,
    isLoggedIn
  }
})
