import { ElMessage } from 'element-plus'
export type Row = Record<string, any>
let csrf=''
export async function renewCsrf(){const r=await fetch('/api/auth/csrf');if(!r.ok)throw new Error('无法连接后端服务');csrf=(await r.json()).token}
export async function api(path:string,body?:Row,method='POST',key?:string):Promise<any>{
  const write=body!==undefined
  if(write&&!csrf)await renewCsrf()
  const r=await fetch('/api'+path,{method:write?method:'GET',credentials:'same-origin',headers:write?{'Content-Type':'application/json','X-CSRF-TOKEN':csrf,'Idempotency-Key':key||crypto.randomUUID()}:undefined,body:write?JSON.stringify(body):undefined})
  const result=await r.json().catch(()=>({message:'服务器返回了无效响应'}))
  if(!r.ok){if(r.status===401)window.dispatchEvent(new Event('erp-session-expired'));throw new Error(result.message||'操作失败，请稍后重试')}
  return result
}
export async function login(username:string,password:string){await renewCsrf();const r=await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded','X-CSRF-TOKEN':csrf},body:new URLSearchParams({username,password})});const b=await r.json();if(!r.ok)throw new Error(b.message);await renewCsrf();return api('/auth/me')}
export async function logout(){await api('/auth/logout',{});csrf=''}
export function error(e:unknown){ElMessage.error(e instanceof Error?e.message:'请求失败')}
export const money=(v:any)=>Number(v||0).toLocaleString('zh-CN',{style:'currency',currency:'CNY'})
export const date=(v:any)=>v?String(v).replace('T',' ').slice(0,19):'—'
export const labels:Record<string,string>={DRAFT:'草稿',APPROVED:'已审核',PARTIAL:'部分完成',RECEIVED:'已收货',CANCELLED:'已取消',PENDING:'待审核',PICKED:'已拣货',SHIPPED:'已发货',COMPLETED:'已完成',IN_TRANSIT:'运输中',DELIVERED:'已签收',REQUESTED:'待审批',REJECTED:'已拒绝',OPEN:'未结清',SETTLED:'已结清',RECEIVABLE:'销售应收',PAYABLE:'采购应付',CUSTOMER_REFUND:'客户退款',SUPPLIER_REFUND:'供应商退款',ADMIN:'管理员',SALES:'销售专员',AFTER_SALES:'售后专员',OPERATOR:'运营专员',BUYER:'采购专员',WAREHOUSE:'仓库管理员',FINANCE:'财务专员',VIEWER:'只读观察员',PURCHASE_IN:'采购入库',PURCHASE_RETURN:'采购退货',RESERVE:'订单预占',RELEASE:'取消释放',SHIP:'发货出库',SALES_RETURN:'售后入库',COUNT:'库存盘点',TRANSFER:'仓库调拨',TRANSFER_OUT:'调拨出库',TRANSFER_IN:'调拨入库',SUPPLIER:'供应商',CUSTOMER:'客户',SHOP:'店铺',CHANNEL:'物流渠道',CATEGORY:'商品分类',UNIT:'计量单位',BANK:'银行转账',PLATFORM:'平台结算',CASH:'现金'}
export function label(v:any){return labels[String(v)]||v||'—'}
export function tone(v:any){if(['CANCELLED','REJECTED'].includes(v))return 'info';if(['RECEIVED','COMPLETED','DELIVERED','SETTLED'].includes(v))return 'success';if(['PENDING','REQUESTED','OPEN','DRAFT','PARTIAL'].includes(v))return 'warning';return 'primary'}
