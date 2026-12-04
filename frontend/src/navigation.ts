import { ChartNoAxesCombined, ShoppingBag, Warehouse, Wallet, Settings } from 'lucide-vue-next'

// 一级按工作场景组织，业务页面通过第二级页签进入。
export const workspaces = [
  { id: 'analysis', name: '经营分析', icon: ChartNoAxesCombined, home: 'dashboard', pages: [
    { id: 'dashboard', name: '经营概览' }, { id: 'bi', name: '销售 BI' }
  ] },
  { id: 'business', name: '订单业务', icon: ShoppingBag, home: 'orders', pages: [
    { id: 'orders', name: '销售订单' }, { id: 'purchases', name: '采购管理' }, { id: 'returns', name: '售后退货' }
  ] },
  { id: 'warehouse', name: '仓储履约', icon: Warehouse, home: 'inventory', pages: [
    { id: 'inventory', name: '库存管理' }, { id: 'shipments', name: '发货物流' }
  ] },
  { id: 'settlements', name: '收支结算', icon: Wallet, home: 'settlements', pages: [
    { id: 'settlements', name: '收支结算' }
  ] },
  { id: 'settings', name: '基础设置', icon: Settings, home: 'catalog', pages: [
    { id: 'catalog', name: '业务资料' }, { id: 'system', name: '团队与权限' }
  ] }
]

export const retiredPages: Record<string, string> = { reports: 'bi', learn: 'dashboard' }
