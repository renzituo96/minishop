import request from '@/utils/request'

export const marketingApi = {
  listPublicCoupons: (shopId?: number) => request.get<any, any[]>('/marketing/coupons', { params: { shopId } }),
  listManageCoupons: () => request.get<any, any[]>('/marketing/coupons/manage'),
  createCoupon: (data: any) => request.post<any, number>('/marketing/coupons', data),
  deleteCoupon: (id: number) => request.delete<any, void>(`/marketing/coupons/${id}`),
  receiveCoupon: (id: number) => request.post<any, number>(`/marketing/coupons/${id}/receive`),
  listMyCoupons: (status?: string) => request.get<any, any[]>('/marketing/coupons/my', { params: { status } }),

  listSeckill: () => request.get<any, any[]>('/marketing/seckill'),
  listAdminSeckill: () => request.get<any, any[]>('/marketing/seckill/admin'),
  createSeckillActivity: (data: any) => request.post<any, number>('/marketing/seckill/activities', data),
  addSeckillGoods: (data: any) => request.post<any, number>('/marketing/seckill/goods', data),
  deleteSeckillGoods: (id: number) => request.delete<any, void>(`/marketing/seckill/goods/${id}`),

  listBanners: () => request.get<any, any[]>('/marketing/banners'),
  listAdminBanners: () => request.get<any, any[]>('/marketing/banners/admin'),
  createBanner: (data: any) => request.post<any, number>('/marketing/banners', data),
  updateBanner: (id: number, data: any) => request.put<any, void>(`/marketing/banners/${id}`, data),
  deleteBanner: (id: number) => request.delete<any, void>(`/marketing/banners/${id}`)
}

export const dashboardApi = {
  admin: () => request.get<any, any>('/dashboard/admin'),
  seller: () => request.get<any, any>('/dashboard/seller')
}

export const userAdminApi = {
  page: (params?: any) => request.get<any, any>('/users/page', { params }),
  list: () => request.get<any, any[]>('/users'),
  create: (data: any) => request.post<any, number>('/users', data),
  updateStatus: (id: number, status: number) => request.patch<any, void>(`/users/${id}/status`, { status }),
  delete: (id: number) => request.delete<any, void>(`/users/${id}`)
}
