export type BiFilters = { from: string; to: string; shop_id?: number; warehouse_id?: number; product_id?: number }
export type BiMetrics = { gross_sales: number; sales_returns: number; net_sales: number; shipped_orders: number; shipped_qty: number; returned_qty: number }
export type BiOverview = {
  from: string; to: string; previous_from: string; previous_to: string
  current: BiMetrics; previous: BiMetrics
  gross_sales_change?: number; sales_returns_change?: number; net_sales_change?: number; shipped_orders_change?: number
}
export type BiTrend = BiMetrics & { period: string; from: string; to: string }
export type BiRanking = BiMetrics & { id: number; name: string; code: string }
export type BiDetail = {
  event_type: 'SALE' | 'RETURN'; event_time: string; source_id: number; source_no: string
  order_id: number; order_no: string; shop_name: string; warehouse_name: string
  sku: string; product_name: string; shipped_qty: number; returned_qty: number
  gross_sales: number; sales_returns: number; net_sales: number
}
export type BiPage = { items: BiDetail[]; total: number; page: number; size: number }
export function biParams(filters: BiFilters, extra: Record<string, string | number> = {}) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries({ ...filters, ...extra })) {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value))
  }
  return params.toString()
}
export function businessDate(offset = 0) {
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date())
  const part = (type: string) => today.find(p => p.type === type)!.value
  const date = new Date(`${part('year')}-${part('month')}-${part('day')}T00:00:00Z`)
  date.setUTCDate(date.getUTCDate() + offset)
  return date.toISOString().slice(0, 10)
}
