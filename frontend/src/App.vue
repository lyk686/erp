<script setup lang="ts">
import { computed,defineAsyncComponent,nextTick,onMounted,onUnmounted,reactive,ref,watch } from 'vue'
import { ElMessage,ElMessageBox } from 'element-plus'
import { Boxes,ShoppingCart,ShoppingBag,Truck,Wallet,ChartNoAxesCombined,Search,Plus,ArrowUpRight,ArrowRight,ChevronDown,ChevronRight,RefreshCw,Download,Package,Clock,Activity,LogOut,KeyRound,ShieldCheck } from 'lucide-vue-next'
import { api,login,logout,renewCsrf,error,money,date,label,tone } from './api'
import type { Row } from './api'
import { columns,statuses,pageMeta } from './config'
import DataTable from './components/DataTable.vue'
import WorkflowForm from './components/WorkflowForm.vue'
import { workspaces,retiredPages } from './navigation'
const SalesBi=defineAsyncComponent(()=>import('./components/SalesBi.vue'))
const OverviewChart=defineAsyncComponent(()=>import('./components/OverviewChart.vue'))

const user=ref<Row|null>(null),starting=ref(true),loginBusy=ref(false),loginError=ref(''),loginForm=reactive({username:'admin',password:''})
const page=ref('dashboard'),tab=ref(''),rows=ref<Row[]>([]),total=ref(0),loading=ref(false),busy=ref(false),pageNumber=ref(1),pageSize=ref(15)
const q=ref(''),status=ref(''),warehouseFilter=ref(''),lowOnly=ref(false),globalSearch=ref('')
const lookups=ref<Row>({masters:[],products:[],mappings:[]}),dashboard=ref<Row>({trend:[],recent_orders:[],recent_activity:[]})
const detailOpen=ref(false),detailLoading=ref(false),detail=ref<Row>({}),detailResource=ref('')
const modal=ref(false),formMode=ref(''),formContext=ref<Row>({})
const biPage=ref<InstanceType<typeof SalesBi>|null>(null)
const localDate=(d:Date)=>[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')
const allowed=(permission:string)=>!!user.value?.permissions?.includes(permission)
const canRead=(resource:string)=>allowed('read:'+resource)
const departmentHome=computed(()=>({SALES:'orders',OPERATOR:'bi',BUYER:'purchases',WAREHOUSE:'inventory',AFTER_SALES:'returns',FINANCE:'settlements'} as Record<string,string>)[user.value?.role]||'dashboard')
const canViewPage=(id:string)=>canRead(({catalog:'products',system:'users'} as Record<string,string>)[id]||id)
const visibleWorkspaces=computed(()=>workspaces.map(w=>({...w,pages:w.pages.filter(p=>canViewPage(p.id))})).filter(w=>w.pages.length))
const workspace=computed(()=>visibleWorkspaces.value.find(w=>w.pages.some(p=>p.id===page.value))||visibleWorkspaces.value[0]||workspaces[0]!)
const workspaceTabs=computed(()=>workspace.value.pages)
const meta=computed(()=>pageMeta[page.value]||pageMeta.dashboard)
const masterKinds=['SUPPLIER','CUSTOMER','SHOP','WAREHOUSE','CHANNEL','CATEGORY','UNIT']
const tabs=computed(()=>page.value==='catalog'?[{key:'products',name:'商品与 SKU'},...masterKinds.map(k=>({key:k,name:label(k)})),{key:'mappings',name:'SKU 映射'}]:page.value==='inventory'?[{key:'inventory',name:'库存余额'},{key:'ledger',name:'库存流水'},{key:'operations',name:'盘点与调拨'}]:page.value==='system'?[{key:'users',name:'团队账号'},{key:'roles',name:'角色与权限'},{key:'audit',name:'操作日志'}]:[])
const resource=computed(()=>page.value==='catalog'?(masterKinds.includes(tab.value)?'masters':tab.value||'products'):page.value==='inventory'?tab.value||'inventory':page.value==='system'?tab.value||'users':page.value)
const tableColumns=computed(()=>columns[resource.value]||[])
const isList=computed(()=>!['dashboard','bi'].includes(page.value)&&resource.value!=='roles')
const editable=computed(()=>['products','masters','mappings'].includes(resource.value)?allowed('catalog:manage'):resource.value==='users'?allowed('users:manage'):false)
const hasDetails=computed(()=>['purchases','orders','shipments','returns','settlements'].includes(resource.value)||editable.value)
const createMode=computed(()=>({products:allowed('catalog:manage')?'product':'',masters:allowed('catalog:manage')?'master':'',mappings:allowed('catalog:manage')?'mapping':'',purchases:allowed('purchases:manage')?'purchase':'',orders:allowed('orders:create')?'order':'',returns:allowed('returns:create')?'return':'',users:allowed('users:manage')?'user':''}[resource.value]||''))
const createText=computed(()=>({products:'新建商品',masters:'新增'+label(tab.value),mappings:'新增映射',purchases:'新建采购单',orders:'新建订单',returns:'申请售后',users:'新增用户'}[resource.value]||'新建'))
const warehouses=computed(()=>lookups.value.masters.filter((x:Row)=>x.kind==='WAREHOUSE'))
const todayLabel=computed(()=>new Intl.DateTimeFormat('zh-CN',{month:'long',day:'numeric',weekday:'long'}).format(new Date()))
const kpis=computed(()=>[{name:'净发货销售额',value:money(dashboard.value.net_sales),note:'发货销售额 − 已验收退货额',icon:ChartNoAxesCombined},{name:'待审核订单',value:dashboard.value.pending_orders??0,note:'审核通过后预占库存',icon:ShoppingBag,page:'orders'},{name:'待发货任务',value:dashboard.value.pending_shipments??0,note:'待拣货及待出库',icon:Truck,page:'shipments'},{name:'库存预警',value:dashboard.value.low_stock??0,note:'可用库存低于安全库存',icon:Package,page:'inventory'}])
let loadSequence=0
function navigate(next:string){window.location.hash=next}
function readHash(){const raw=window.location.hash.slice(1),p=retiredPages[raw]||raw;const next=pageMeta[p]?p:'dashboard';page.value=user.value&&!canViewPage(next)?departmentHome.value:next;if(window.location.hash!=='#'+page.value)window.history.replaceState(null,'','#'+page.value)}
function resetFilters(){q.value='';status.value='';warehouseFilter.value='';lowOnly.value=false;pageNumber.value=1}
function queryString(){const p=new URLSearchParams({page:String(pageNumber.value),size:String(pageSize.value)});if(q.value)p.set('q',q.value);if(status.value)p.set('status',status.value);if(resource.value==='masters')p.set('kind',tab.value);if(warehouseFilter.value)p.set('warehouse_id',warehouseFilter.value);if(lowOnly.value)p.set('low','true');return p.toString()}
async function loadList(){if(!isList.value)return;const n=++loadSequence;loading.value=true;try{const r=await api('/'+resource.value+'?'+queryString());if(n===loadSequence){rows.value=r.items;total.value=r.total}}catch(e){if(n===loadSequence)error(e)}finally{if(n===loadSequence)loading.value=false}}
async function loadDashboard(){if(!canRead('dashboard')){dashboard.value={trend:[],recent_orders:[],recent_activity:[]};return}try{dashboard.value=await api('/dashboard')}catch(e){error(e)}}
async function loadLookups(){lookups.value=await api('/lookups')}
async function refresh(){if(page.value==='dashboard')await loadDashboard();else if(page.value==='bi')await biPage.value?.reload();else await loadList()}
function search(){pageNumber.value=1;loadList()}
function clearSearch(){q.value='';search()}
function openForm(mode:string,context:Row={}){formMode.value=mode;formContext.value=context;modal.value=true}
function newRecord(){openForm(createMode.value,resource.value==='masters'?{kind:tab.value}:{})}
async function viewDetail(row:Row,res=resource.value){
  if(!canRead(res)){error(new Error('当前账号无权查看该业务'));return}
  if(['products','masters','mappings','users'].includes(res)){if(editable.value)openForm(({products:'product',masters:'master',mappings:'mapping',users:'user'} as Row)[res],row);return}
  detailResource.value=res;detailOpen.value=true;detailLoading.value=true;try{detail.value=await api('/detail/'+res+'/'+row.id)}catch(e){error(e);detailOpen.value=false}finally{detailLoading.value=false}
}
async function saved(){modal.value=false;ElMessage.success('操作已保存');if(formMode.value==='password'){sessionExpired();return}try{await Promise.all([loadLookups(),loadDashboard(),refresh()]);if(user.value&&detailOpen.value)await viewDetail(detail.value,detailResource.value)}catch(e){if(user.value)error(e)}}
async function act(action:string,title:string){
  try{await ElMessageBox.confirm('确认'+title+'？操作完成后会记录业务轨迹。','确认业务操作',{confirmButtonText:'确认'+title,cancelButtonText:'取消',type:'warning'});busy.value=true;await api('/'+detailResource.value+'/'+detail.value.id+'/'+action,{});ElMessage.success(title+'成功');await Promise.all([refresh(),loadDashboard()]);await viewDetail(detail.value,detailResource.value)}catch(e){if(e!=='cancel'&&e!=='close')error(e)}finally{busy.value=false}
}
async function signIn(){loginError.value='';loginBusy.value=true;try{user.value=await login(loginForm.username,loginForm.password);loginForm.password='';readHash();await Promise.all([loadLookups(),loadDashboard()]);await refresh()}catch(e){loginError.value=e instanceof Error?e.message:'登录失败'}finally{loginBusy.value=false}}
async function signOut(){try{await logout();sessionExpired()}catch(e){error(e)}}
function sessionExpired(){user.value=null;detailOpen.value=false;modal.value=false;rows.value=[];lookups.value={masters:[],products:[],mappings:[]}}
async function topSearch(){if(!canRead('orders'))return;if(page.value!=='orders'){page.value='orders';window.location.hash='orders';await nextTick()}resetFilters();q.value=globalSearch.value;search()}
async function exportData(){try{const res=resource.value;const params=queryString();const r=await fetch('/api/export/'+res+'?'+params);if(!r.ok){const b=await r.json();throw new Error(b.message)}const url=URL.createObjectURL(await r.blob());const a=document.createElement('a');a.href=url;a.download=res+'-'+localDate(new Date())+'.csv';a.click();URL.revokeObjectURL(url)}catch(e){error(e)}}
const detailActions=computed(()=>{
 const d=detail.value,r=detailResource.value,s=d.status;const a:{title:string,action?:string,mode?:string,danger?:boolean}[]=[]
 if(r==='purchases'){
  if(allowed('purchases:manage')&&s==='DRAFT')a.push({title:'审核采购单',action:'approve'})
  if(allowed('purchases:receive')&&['APPROVED','PARTIAL'].includes(s))a.push({title:'登记收货',mode:'receivePurchase'})
  if(allowed('purchases:manage')&&['PARTIAL','RECEIVED'].includes(s)&&d.lines?.some((l:Row)=>l.received>l.returned))a.push({title:'采购退货',mode:'purchaseReturn'})
  if(allowed('purchases:manage')&&['DRAFT','APPROVED'].includes(s))a.push({title:'取消采购',action:'cancel',danger:true})
 }
 if(r==='orders'){
  if(allowed('orders:manage')&&s==='PENDING')a.push({title:'审核并预占',action:'approve'})
  if(allowed('orders:manage')&&['PENDING','APPROVED','PICKED'].includes(s))a.push({title:'取消订单',action:'cancel',danger:true})
  if(allowed('returns:create')&&['SHIPPED','COMPLETED'].includes(s)&&d.lines?.some((l:Row)=>l.returnable>0))a.push({title:'申请售后',mode:'return'})
 }
 if(r==='shipments'&&allowed('shipments:manage')){if(s==='PENDING')a.push({title:'确认拣货',action:'pick'});if(s==='PICKED')a.push({title:'出库发货',mode:'ship'});if(['SHIPPED','IN_TRANSIT'].includes(s))a.push({title:'模拟物流回传',mode:'track'})}
 if(r==='returns'){if(allowed('returns:review')&&s==='REQUESTED')a.push({title:'批准售后',action:'approve'},{title:'拒绝申请',action:'reject',danger:true});if(allowed('returns:receive')&&s==='APPROVED')a.push({title:'退货验收',mode:'receiveReturn'})}
 if(r==='settlements'&&allowed('settlements:manage')&&s!=='SETTLED')a.push({title:'登记收付款',mode:'pay'})
 return a
})
function detailAction(a:{title:string,action?:string,mode?:string}){if(a.mode)openForm(a.mode,a.mode==='return'?{order_id:detail.value.id}:detail.value);else if(a.action)act(a.action,a.title)}
const detailSummary=computed(()=>{const d=detail.value;return [{name:'业务状态',value:label(d.status)},{name:'业务金额',value:money(d.total??d.order_total??d.amount)},{name:'往来方',value:d.supplier_name||d.customer_name||d.partner||'—'},{name:'关联订单',value:d.order_no||d.external_no||d.source_no||'—'},{name:'业务仓库',value:d.warehouse_name||'—'},{name:'创建时间',value:date(d.created_at)}]})
const lineColumns=computed(()=>[{key:'sku',label:'SKU'},{key:'product_name',label:'商品名称'},{key:'qty',label:'数量'},{key:'price',label:'单价',type:'money' as const},...(detailResource.value==='purchases'?[{key:'received',label:'累计收货'},{key:'returned',label:'累计退货'}]:detailResource.value==='returns'?[{key:'good_qty',label:'良品'},{key:'damaged_qty',label:'报损'}]:detailResource.value==='orders'?[{key:'returnable',label:'剩余可退'}]:[])])
const permissions=[{role:'ADMIN',description:'全部业务与账号权限管理'},{role:'SALES',description:'销售建单、审核取消、售后申请及发货进度查询'},{role:'OPERATOR',description:'销售BI分析、平台订单同步及销售履约查询'},{role:'BUYER',description:'采购建单审核、采购退货、基础资料维护及库存查询'},{role:'WAREHOUSE',description:'采购收货、售后验收、库存盘点调拨、拣货发货'},{role:'AFTER_SALES',description:'查询原销售订单、申请及审批售后退货'},{role:'FINANCE',description:'查询结算台账、登记收付款及退款'},{role:'VIEWER',description:'管理观察角色，可查询业务及分析数据，无写入和账号管理权限'}]
watch(page,async()=>{tab.value=page.value==='catalog'?'products':page.value==='inventory'?'inventory':page.value==='system'?'users':'';resetFilters();rows.value=[];if(user.value)await refresh()})
watch(tab,()=>{resetFilters();if(user.value)loadList()})
onMounted(async()=>{window.addEventListener('hashchange',readHash);window.addEventListener('erp-session-expired',sessionExpired);readHash();try{await renewCsrf();const r=await fetch('/api/auth/me');if(r.ok){user.value=await r.json();readHash();await Promise.all([loadLookups(),loadDashboard()]);await refresh()}}catch(e){loginError.value='后端尚未连接，请确认服务已启动'}finally{starting.value=false}})
onUnmounted(()=>{window.removeEventListener('hashchange',readHash);window.removeEventListener('erp-session-expired',sessionExpired)})
</script>

<template>
 <div v-if="starting" class="startup"><div class="brand-mark"><Boxes :size="30"/></div><p>正在连接澄川 ERP…</p></div>
 <div v-else-if="!user" class="login-layout">
  <section class="login-story">
   <div class="brand"><div class="brand-mark"><Boxes :size="24" :stroke-width="1.5"/></div><span>澄川 <small>ERP</small></span></div>
   <div class="story-copy"><span class="eyebrow">A CLEARER WAY TO WORK</span><h1>让业务有序，<br/><span>让增长有据。</span></h1><p>采购、订单、库存与结算。<br/>每一个环节，在同一个工作空间清晰相连。</p>
    <div class="story-flow" aria-hidden="true"><article><ShoppingCart :size="23" :stroke-width="1.5"/><div><strong>采购与库存</strong><small>从到货入库，到每一件商品的流转。</small></div><span>01</span></article><article><Truck :size="23" :stroke-width="1.5"/><div><strong>订单与履约</strong><small>让销售、仓储和售后有序协同。</small></div><span>02</span></article><article><ChartNoAxesCombined :size="23" :stroke-width="1.5"/><div><strong>经营与洞察</strong><small>在每一笔真实业务中，发现增长线索。</small></div><span>03</span></article></div>
   </div><span class="story-footer">澄川 ERP · 跨境业务协同平台</span>
  </section>
  <section class="login-side"><div class="login-card"><div class="login-emblem"><Boxes :size="29" :stroke-width="1.3"/></div><span class="eyebrow">YOUR WORKSPACE, CONNECTED</span><h2>欢迎回来</h2><p class="muted">登录账号，开始今天的工作。</p><el-alert v-if="loginError" :title="loginError" type="error" :closable="false" class="login-error"/><el-form label-position="top" @submit.prevent="signIn"><el-form-item label="登录账号"><el-input v-model="loginForm.username" size="large" autocomplete="username" placeholder="请输入账号"/></el-form-item><el-form-item label="登录密码"><el-input v-model="loginForm.password" type="password" show-password size="large" autocomplete="current-password" placeholder="请输入密码"/></el-form-item><el-button native-type="submit" type="primary" size="large" class="login-submit" :loading="loginBusy">进入工作空间 <ArrowRight :size="16"/></el-button></el-form><div class="login-help"><ShieldCheck :size="17"/><p>请使用管理员分配的工作账号。<br/>登录后将展示与你职责对应的业务与操作。</p></div></div><span class="login-copyright">CHENGCHUAN · BUSINESS WORKSPACE</span></section>
 </div>
 <div v-else class="app-layout">
  <aside class="sidebar"><a href="#dashboard" class="brand"><div class="brand-mark"><Boxes :size="24" :stroke-width="1.7"/></div><span>澄川 <small>ERP</small></span></a><div class="workspace-select"><div class="workspace-avatar">澄</div><div><strong>跨境电商工作空间</strong><span>跨境业务协同</span></div><ChevronDown :size="14"/></div><span class="nav-caption">业务管理</span><nav><button v-for="n in visibleWorkspaces" :key="n.id" :aria-label="n.name" :class="{active:workspace.id===n.id}" @click="navigate(n.pages[0]!.id)"><component :is="n.icon" :size="19" :stroke-width="1.6"/><span>{{n.name}}</span><b v-if="n.id==='business'&&dashboard.pending_orders">{{dashboard.pending_orders}}</b><b v-if="n.id==='warehouse'&&dashboard.pending_shipments">{{dashboard.pending_shipments}}</b></button></nav><div class="sidebar-bottom"><p class="sidebar-note">连接每一步业务。</p><div class="local-indicator"><i/> 工作空间已就绪 <span>澄川 ERP</span></div></div></aside>
  <div class="main-shell"><header class="topbar"><div class="breadcrumb"><span>{{workspace.name}}</span><ChevronRight :size="14"/><strong>{{meta.title}}</strong></div><div class="topbar-actions"><div v-if="canRead('orders')" class="global-search"><Search :size="16"/><input v-model="globalSearch" aria-label="搜索订单" placeholder="搜索订单，回车查询" @keyup.enter="topSearch"/><kbd>↵</kbd></div><el-dropdown trigger="click" @command="(c:string)=>c==='logout'?signOut():openForm('password')"><button class="profile-button"><span class="profile-avatar">{{user.display_name.slice(0,1)}}</span><span>{{user.display_name}}<small>{{label(user.role)}}</small></span><ChevronDown :size="13"/></button><template #dropdown><el-dropdown-menu><el-dropdown-item command="password"><KeyRound :size="15"/> 修改密码</el-dropdown-item><el-dropdown-item command="logout" divided><LogOut :size="15"/> 退出登录</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div></header>
  <main class="page-content"><div class="page-heading"><div><span class="eyebrow">{{meta.eyebrow}}</span><h1>{{page==='dashboard'?'你好，'+user.display_name:meta.title}}<span v-if="page==='dashboard'" class="greeting-dot">.</span></h1><p>{{meta.sub}}</p></div><div class="page-heading-actions"><span v-if="page==='dashboard'" class="today"><Clock :size="15"/>{{todayLabel}}</span><el-button @click="refresh"><RefreshCw :size="15"/> 刷新</el-button><el-button v-if="page==='dashboard'&&allowed('orders:create')" type="primary" @click="openForm('order')"><Plus :size="16"/> 新建订单</el-button><el-button v-if="createMode&&isList" type="primary" @click="newRecord"><Plus :size="16"/>{{createText}}</el-button></div></div>

   <nav v-if="workspaceTabs.length>1" class="workspace-tabs" aria-label="工作区页面"><button v-for="item in workspaceTabs" :key="item.id" :class="{active:page===item.id}" :aria-current="page===item.id?'page':undefined" @click="navigate(item.id)">{{item.name}}</button></nav>

   <template v-if="page==='dashboard'">
    <div class="kpi-grid"><button v-for="(k,i) in kpis" :key="k.name" :class="['kpi-card',{accent:i===0}]" :disabled="!k.page" @click="k.page&&navigate(k.page)"><div class="kpi-top"><span>{{k.name}}</span><component :is="k.icon" :size="19" :stroke-width="1.5"/></div><strong>{{k.value}}</strong><div class="kpi-foot"><span>{{k.note}}</span><ArrowUpRight v-if="k.page" :size="16"/></div></button></div>
    <div class="dashboard-middle"><section class="panel sales-chart"><div class="section-title"><div><h3>发货销售趋势</h3><p class="muted small">最近 7 天 · 按实际发货时间统计</p></div><span class="legend"><i/> 发货销售额</span></div><OverviewChart :points="dashboard.trend"/></section><section class="panel todo-panel"><div class="section-title"><h3>今日业务待办</h3><span class="eyebrow">TO DO</span></div><button class="todo-item" @click="navigate('orders')"><span class="todo-icon"><ShoppingBag :size="19"/></span><div><strong>处理待审核订单</strong><small>确认订单并预占可用库存</small></div><b>{{dashboard.pending_orders}}</b><ChevronRight :size="16"/></button><button class="todo-item" @click="navigate('shipments')"><span class="todo-icon"><Truck :size="19"/></span><div><strong>跟进待发货任务</strong><small>完成拣货与出库登记</small></div><b>{{dashboard.pending_shipments}}</b><ChevronRight :size="16"/></button><button class="todo-item" @click="navigate('inventory')"><span class="todo-icon"><Package :size="19"/></span><div><strong>关注库存预警</strong><small>检查可用库存与补货需求</small></div><b>{{dashboard.low_stock}}</b><ChevronRight :size="16"/></button><div class="cash-summary"><span>待收款 <strong>{{money(dashboard.receivable)}}</strong></span><span>待付款 <strong>{{money(dashboard.payable)}}</strong></span></div></section></div>
    <section class="panel recent-orders"><div class="section-title"><div><h3>最近订单</h3><p class="muted small">从最新业务记录，跟进履约进度</p></div><el-button text type="primary" @click="navigate('orders')">查看全部 <ArrowRight :size="15"/></el-button></div><DataTable :rows="dashboard.recent_orders" :columns="[columns.orders[0]!,columns.orders[1]!,columns.orders[4]!,columns.orders[5]!,columns.orders[6]!]" actions @detail="r=>viewDetail(r,'orders')"/></section>
    <div class="dashboard-bottom"><section class="panel activity-panel"><div class="section-title"><h3>最新业务动态</h3><Activity :size="18" class="muted"/></div><div v-for="a in dashboard.recent_activity.slice(0,4)" :key="a.id" class="activity-row"><span class="activity-dot"/><div><strong>{{a.action}}</strong><p>{{a.detail}}</p></div><time>{{date(a.created_at).slice(11,16)}}</time></div></section></div>
   </template>


   <template v-else-if="page==='bi'"><SalesBi ref="biPage" :lookups="lookups" @detail="(row,res)=>viewDetail(row,res)"/></template>

   <template v-else>
    <div v-if="tabs.length" class="section-tabs"><button v-for="t in tabs" :key="t.key" :class="{active:tab===t.key}" @click="tab=t.key">{{t.name}}</button></div>
    <div v-if="resource==='roles'" class="panel"><h3>固定业务角色</h3><p class="muted">按部门角色开放菜单、查询、导出和业务操作；关联明细与表单选项同步裁剪。当前采用固定角色，部门内业务数据共享。</p><div v-for="r in permissions" :key="r.role" class="permission-row"><span class="role-icon"><ShieldCheck :size="20"/></span><strong>{{label(r.role)}}</strong><code>{{r.role}}</code><p>{{r.description}}</p></div></div>
    <section v-else class="panel list-panel">
     <div class="list-toolbar"><div class="filters"><el-input v-model="q" clearable placeholder="搜索单号、名称或关键词" @keyup.enter="search" @clear="clearSearch"><template #prefix><Search :size="16"/></template></el-input><el-select v-if="statuses[resource]" v-model="status" placeholder="全部状态" clearable @change="search"><el-option v-for="s in statuses[resource]" :key="s" :label="resource==='shipments'&&s==='PENDING'?'待拣货':label(s)" :value="s"/></el-select><el-select v-if="['inventory','ledger','operations'].includes(resource)" v-model="warehouseFilter" placeholder="全部仓库" clearable @change="search"><el-option v-for="w in warehouses" :key="w.id" :value="String(w.id)" :label="w.name"/></el-select><el-checkbox v-if="resource==='inventory'" v-model="lowOnly" @change="search">仅看预警</el-checkbox><el-button @click="search">查询</el-button></div><div class="list-tools"><el-button v-if="resource==='orders'&&allowed('orders:sync')" @click="openForm('sync')">模拟同步</el-button><el-button v-if="resource==='inventory'&&allowed('inventory:manage')" @click="openForm('count')">库存盘点</el-button><el-button v-if="resource==='inventory'&&allowed('inventory:manage')" @click="openForm('transfer')">仓库调拨</el-button><el-button @click="exportData"><Download :size="15"/> 导出</el-button></div></div>
     <div v-if="page==='shipments'" class="inline-note"><Truck :size="15"/> 物流事件为本地模拟数据。发货前请先确认拣货，实际扣减发生在出库时。</div><div v-if="page==='settlements'" class="inline-note"><Wallet :size="15"/> 本模块为业务结算台账，登记操作不会实际划转资金。</div>
     <DataTable max-height="calc(100vh - 420px)" :rows="rows" :columns="tableColumns" :loading="loading" :actions="hasDetails" @detail="r=>viewDetail(r)"/>
     <div class="table-footer"><span class="muted small">共 {{total}} 条记录 <span v-if="resource==='inventory'">· 可用库存 = 实际 − 预占</span></span><el-pagination v-model:current-page="pageNumber" v-model:page-size="pageSize" :total="total" :page-sizes="[15,30,50]" layout="sizes, prev, pager, next" @current-change="loadList" @size-change="search"/></div>
    </section>
   </template>
   <footer class="page-footer"><span>澄川 ERP · 让业务流转清晰可见</span><span>跨境业务协同平台 <i/> CHENGCHUAN</span></footer>
  </main></div>

  <el-drawer v-model="detailOpen" size="860px" class="detail-drawer" :with-header="false" destroy-on-close><div v-loading="detailLoading" class="detail-content"><div class="detail-title"><div><span class="eyebrow">DOCUMENT DETAILS</span><h2>{{detail.doc_no}}</h2><el-tag :type="tone(detail.status)" round>{{detailResource==='shipments'&&detail.status==='PENDING'?'待拣货':label(detail.status)}}</el-tag></div><el-button text @click="detailOpen=false" aria-label="关闭详情">✕</el-button></div><div v-if="detailActions.length" class="detail-actions"><el-button v-for="(a,i) in detailActions" :key="a.title" :type="a.danger?'danger':i===0?'primary':'default'" :plain="a.danger" :loading="busy" @click="detailAction(a)">{{a.title}}</el-button></div><div class="detail-summary"><div v-for="s in detailSummary" :key="s.name"><span>{{s.name}}</span><strong>{{s.value}}</strong></div></div><p v-if="detail.notes||detail.reason||detail.address" class="detail-note">{{detail.notes||detail.reason||detail.address}}</p>
   <section v-if="detail.lines" class="detail-section"><h3>商品明细</h3><DataTable :rows="detail.lines" :columns="lineColumns"/></section>
   <section v-if="detail.shipments?.length" class="detail-section"><h3>关联发货单</h3><div v-for="s in detail.shipments" :key="s.id" class="linked-document"><div><strong class="mono">{{s.doc_no}}</strong><p>{{label(s.status)}} · {{s.tracking_no||'尚未发货'}}</p></div><el-button text type="primary" @click="viewDetail(s,'shipments')">查看发货单 <ArrowRight :size="14"/></el-button></div></section>
   <section v-if="detail.receipts?.length" class="detail-section"><h3>分批收货记录</h3><DataTable :rows="detail.receipts" :columns="[{key:'doc_no',label:'入库单号'},{key:'amount',label:'实收金额',type:'money'},{key:'created_at',label:'收货时间',type:'date'}]"/></section>
   <section v-if="detail.purchase_returns?.length" class="detail-section"><h3>采购退货记录</h3><DataTable :rows="detail.purchase_returns" :columns="[{key:'doc_no',label:'采购退货单'},{key:'qty',label:'退货数量'},{key:'amount',label:'退货金额',type:'money'},{key:'reason',label:'退货原因'}]"/></section>
   <section v-if="detail.returns?.length" class="detail-section"><h3>关联售后</h3><div v-for="r in detail.returns" :key="r.id" class="linked-document"><div><strong class="mono">{{r.doc_no}}</strong><p>{{label(r.status)}} · {{r.reason}}</p></div><el-button text type="primary" @click="viewDetail(r,'returns')">查看售后单 <ArrowRight :size="14"/></el-button></div></section>
   <section v-if="detail.settlements?.length" class="detail-section"><h3>关联结算</h3><div v-for="s in detail.settlements" :key="s.id" class="linked-document"><div><strong>{{label(s.kind)}} · {{money(s.amount)}}</strong><p>已结 {{money(s.paid)}} · {{label(s.status)}}</p></div><el-button text type="primary" @click="viewDetail(s,'settlements')">查看结算单 <ArrowRight :size="14"/></el-button></div></section>
   <section v-if="detail.payments" class="detail-section"><h3>收付款流水</h3><DataTable :rows="detail.payments" :columns="[{key:'amount',label:'本次金额',type:'money'},{key:'method',label:'结算方式',type:'label'},{key:'reference_no',label:'参考号'},{key:'actor',label:'登记人'},{key:'created_at',label:'登记时间',type:'date'}]"/></section>
   <section v-if="detail.ledger?.length" class="detail-section"><h3>关联库存流水</h3><DataTable :rows="detail.ledger" :columns="[columns.ledger[1]!,columns.ledger[3]!,columns.ledger[4]!,columns.ledger[5]!,columns.ledger[6]!,columns.ledger[7]!]"/></section>
   <section v-if="detail.tracking" class="detail-section"><h3>物流轨迹 <el-tag size="small" type="info">本地模拟</el-tag></h3><el-timeline><el-timeline-item v-for="t in detail.tracking" :key="t.id" :timestamp="date(t.created_at)" color="#0071e3"><strong>{{label(t.status)}}</strong><p>{{t.description}}</p></el-timeline-item></el-timeline><el-empty v-if="!detail.tracking.length" description="出库后开始记录物流" :image-size="55"/></section>
   <section class="detail-section"><h3>业务操作轨迹</h3><el-timeline><el-timeline-item v-for="a in detail.timeline||[]" :key="a.id" :timestamp="date(a.created_at)" color="#b7b7bd"><strong>{{a.action}}</strong><p>{{a.detail}}</p><span class="muted small">操作人：{{a.actor}}</span></el-timeline-item></el-timeline></section>
  </div></el-drawer>
  <el-dialog v-model="modal" width="900px" class="workflow-dialog" :show-close="true" :close-on-click-modal="false" destroy-on-close append-to-body><WorkflowForm v-if="modal" :mode="formMode" :context="formContext" :lookups="lookups" @saved="saved" @cancel="modal=false"/></el-dialog>
 </div>
</template>
