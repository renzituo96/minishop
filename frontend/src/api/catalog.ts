import request from '@/utils/request'

export const goodsApi = {
  pagePublic: (params?: any) => request.get<any, any>('/goods', { params }),
  getById: (id: number | string) => request.get<any, any>(`/goods/${id}`),
  pageSeller: (params?: any) => request.get<any, any>('/goods/seller', { params }),
  pageAdmin: (params?: any) => request.get<any, any>('/goods/admin', { params }),
  create: (data: any) => request.post<any, number>('/goods', data),
  update: (id: number, data: any) => request.put<any, void>(`/goods/${id}`, data),
  toggleMarket: (id: number, marketEnable: number) => request.patch<any, void>(`/goods/${id}/market`, { marketEnable }),
  audit: (id: number, data: { auditStatus: string; auditRemark?: string }) => request.patch<any, void>(`/goods/${id}/audit`, data),
  delete: (id: number) => request.delete<any, void>(`/goods/${id}`),
  toggleFavorite: (id: number) => request.post<any, boolean>(`/goods/${id}/favorite`),
  listFavorites: () => request.get<any, any[]>('/goods/favorites')
}

export const categoryApi = {
  tree: () => request.get<any, any[]>('/categories/tree'),
  list: () => request.get<any, any[]>('/categories'),
  create: (data: any) => request.post<any, number>('/categories', data),
  update: (id: number, data: any) => request.put<any, void>(`/categories/${id}`, data),
  delete: (id: number) => request.delete<any, void>(`/categories/${id}`)
}

export const brandApi = {
  list: (keyword?: string) => request.get<any, any[]>('/brands', { params: { keyword } }),
  create: (data: any) => request.post<any, number>('/brands', data),
  update: (id: number, data: any) => request.put<any, void>(`/brands/${id}`, data),
  delete: (id: number) => request.delete<any, void>(`/brands/${id}`)
}

export const shopApi = {
  list: (params?: any) => request.get<any, any[]>('/shops', { params }),
  listAdmin: (params?: any) => request.get<any, any[]>('/shops/admin', { params }),
  getById: (id: number | string) => request.get<any, any>(`/shops/${id}`),
  myShop: () => request.get<any, any>('/shops/my'),
  updateMyShop: (data: any) => request.put<any, any>('/shops/my', data),
  apply: (data: any) => request.post<any, number>('/shops/apply', data),
  audit: (id: number, data: { auditStatus: string; auditRemark?: string }) => request.patch<any, void>(`/shops/${id}/audit`, data),
  updateStatus: (id: number, status: number) => request.patch<any, void>(`/shops/${id}/status`, { status })
}
