import request, { type PortalKey } from '@/utils/request'

export const authApi = {
  login: (data: { username: string; password: string; expectedRole?: string }, portal?: PortalKey) =>
    request.post<any, any>('/auth/login', data, portal ? { headers: { 'X-Portal': portal } } : undefined),
  register: (data: { username: string; password: string; nickname: string; phone?: string; email?: string }) =>
    request.post<any, any>('/auth/register', data),
  me: (portal?: PortalKey) =>
    request.get<any, any>('/auth/me', portal ? { headers: { 'X-Portal': portal } } : undefined),
  updateProfile: (data: any) => request.put<any, any>('/users/profile', data),
  recharge: (amount: number) => request.post<any, void>('/users/recharge', { amount })
}
