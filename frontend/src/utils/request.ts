import axios from 'axios'
import { MessagePlugin } from 'tdesign-vue-next'

export type PortalKey = 'buyer' | 'seller' | 'admin'

export function detectPortal(pathname?: string): PortalKey {
  const path = pathname ?? (typeof window !== 'undefined' ? window.location.pathname : '/')
  if (path.startsWith('/admin')) return 'admin'
  if (path.startsWith('/seller')) return 'seller'
  return 'buyer'
}

export function getPortalToken(portal?: PortalKey): string {
  const p = portal ?? detectPortal()
  return localStorage.getItem(`minishop_token_${p}`) || ''
}

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(config => {
  const portal = (config.headers?.['X-Portal'] as PortalKey | undefined) || detectPortal()
  const token = getPortalToken(portal)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function clearPortalAuth(portal?: PortalKey) {
  const p = portal ?? detectPortal()
  localStorage.removeItem(`minishop_token_${p}`)
  localStorage.removeItem(`minishop_user_${p}`)
  localStorage.removeItem(`minishop_shop_${p}`)
}

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res && typeof res.code === 'number') {
      if (res.code === 200) {
        return res.data
      }
      if (res.code === 401) {
        const portal = (response.config?.headers?.['X-Portal'] as PortalKey | undefined) || detectPortal()
        clearPortalAuth(portal)
      }
      MessagePlugin.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  error => {
    const status = error?.response?.status
    const bodyCode = error?.response?.data?.code
    if (status === 401 || bodyCode === 401) {
      const portal = (error?.config?.headers?.['X-Portal'] as PortalKey | undefined) || detectPortal()
      clearPortalAuth(portal)
    }
    MessagePlugin.error(error?.response?.data?.message || error?.message || '网络异常，请检查后端服务')
    return Promise.reject(error)
  }
)

export default request
