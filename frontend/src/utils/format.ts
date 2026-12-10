export function formatPrice(val: number | string | null | undefined): string {
  const n = Number(val ?? 0)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

export function formatMoney(val: number | string | null | undefined): string {
  return `¥${formatPrice(val)}`
}

export const ORDER_STATUS_MAP: Record<string, { label: string; theme: 'default' | 'primary' | 'warning' | 'success' | 'danger' }> = {
  WAIT_PAY: { label: '待付款', theme: 'warning' },
  WAIT_SHIP: { label: '待发货', theme: 'primary' },
  WAIT_RECEIVE: { label: '待收货', theme: 'primary' },
  COMPLETED: { label: '已完成', theme: 'success' },
  CANCELLED: { label: '已取消', theme: 'default' },
  AFTER_SALE: { label: '售后中', theme: 'danger' }
}

export const AUDIT_STATUS_MAP: Record<string, { label: string; theme: 'default' | 'warning' | 'success' | 'danger' }> = {
  PENDING: { label: '待审核', theme: 'warning' },
  APPROVED: { label: '已通过', theme: 'success' },
  REJECTED: { label: '已驳回', theme: 'danger' }
}

export const AFTER_SALE_STATUS_MAP: Record<string, { label: string; theme: 'warning' | 'success' | 'danger' | 'default' }> = {
  PENDING: { label: '待商家处理', theme: 'warning' },
  APPROVED: { label: '已同意', theme: 'success' },
  COMPLETED: { label: '退款完成', theme: 'success' },
  REJECTED: { label: '已拒绝', theme: 'danger' }
}
