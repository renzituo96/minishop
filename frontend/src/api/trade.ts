import request from '@/utils/request'

export const cartApi = {
  get: () => request.get<any, any>('/cart'),
  add: (data: { goodsId: number; skuId: number; quantity: number }) => request.post<any, number>('/cart', data),
  updateQuantity: (id: number, quantity: number) => request.patch<any, void>(`/cart/${id}/quantity`, { quantity }),
  updateChecked: (id: number, checked: number) => request.patch<any, void>(`/cart/${id}/checked`, { checked }),
  checkAll: (checked: number) => request.patch<any, void>('/cart/check-all', { checked }),
  delete: (id: number) => request.delete<any, void>(`/cart/${id}`)
}

export const addressApi = {
  list: () => request.get<any, any[]>('/addresses'),
  create: (data: any) => request.post<any, number>('/addresses', data),
  update: (id: number, data: any) => request.put<any, void>(`/addresses/${id}`, data),
  setDefault: (id: number) => request.patch<any, void>(`/addresses/${id}/default`),
  delete: (id: number) => request.delete<any, void>(`/addresses/${id}`)
}

export const orderApi = {
  create: (data: any) => request.post<any, any[]>('/orders', data),
  pay: (orderIds: number[], payMethod: string) => request.post<any, void>('/orders/pay', { orderIds, payMethod }),
  ship: (id: number, data: { logisticsCompany: string; trackingNo: string }) => request.patch<any, void>(`/orders/${id}/ship`, data),
  confirmReceive: (id: number) => request.patch<any, void>(`/orders/${id}/receive`),
  cancel: (id: number) => request.patch<any, void>(`/orders/${id}/cancel`),
  getById: (id: number | string) => request.get<any, any>(`/orders/${id}`),
  pageBuyer: (params?: any) => request.get<any, any>('/orders/buyer', { params }),
  pageSeller: (params?: any) => request.get<any, any>('/orders/seller', { params }),
  pageAdmin: (params?: any) => request.get<any, any>('/orders/admin', { params })
}

export const afterSaleApi = {
  apply: (data: { orderId: number; serviceType: string; reason: string; description?: string }) =>
    request.post<any, number>('/after-sales', data),
  handle: (id: number, data: { auditStatus: string; auditRemark?: string }) =>
    request.patch<any, void>(`/after-sales/${id}/handle`, data),
  listBuyer: () => request.get<any, any[]>('/after-sales/buyer'),
  listSeller: () => request.get<any, any[]>('/after-sales/seller'),
  listAdmin: (status?: string) => request.get<any, any[]>('/after-sales/admin', { params: { status } })
}

export const commentApi = {
  create: (data: { orderItemId: number; rating: number; content: string }) => request.post<any, number>('/comments', data),
  reply: (id: number, replyContent: string) => request.patch<any, void>(`/comments/${id}/reply`, { replyContent }),
  listByGoods: (goodsId: number | string) => request.get<any, any[]>(`/comments/goods/${goodsId}`),
  listBySeller: () => request.get<any, any[]>('/comments/seller'),
  listMy: () => request.get<any, any[]>('/comments/my')
}
