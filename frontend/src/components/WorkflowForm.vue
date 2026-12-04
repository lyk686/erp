<script setup lang="ts">
import { computed,onMounted,reactive,ref } from 'vue'
import { api,error,money,label } from '../api'
import type { Row } from '../api'

const props=defineProps<{mode:string,context:Row,lookups:Row}>()
const emit=defineEmits<{saved:[],cancel:[]}>()
const saving=ref(false),sourceOrders=ref<Row[]>([]),source=ref<Row>({}),form=reactive<Row>({}),lines=ref<Row[]>([])
const key=crypto.randomUUID()
type Field={key:string,name:string,type?:string,required?:boolean,options?:{value:any,label:string}[]}
const titles:Record<string,string>={product:'维护商品',master:'维护基础资料',mapping:'维护 SKU 映射',user:'维护团队账号',purchase:'新建采购单',order:'新建销售订单',sync:'模拟平台订单同步',receivePurchase:'采购分批收货',purchaseReturn:'采购退货',count:'库存盘点',transfer:'仓库调拨',ship:'确认出库发货',track:'模拟物流回传',return:'创建售后申请',receiveReturn:'售后退货验收',pay:'登记收付款',password:'修改登录密码'}
const tips:Record<string,string>={purchase:'采购审核不改变库存，仓库实际收货后才增加库存并生成应付。',order:'订单审核时预占库存；确认出库时才扣减实际库存。',sync:'本地模拟同步，不连接外部平台。使用店铺 SKU 映射；相同平台订单号将返回已有订单。',receivePurchase:'输入本次实收数量。支持多次收货，不能超过剩余可收数量。',purchaseReturn:'仅退回已收货且未退过的数量，来源仓库需有足够可用库存。',count:'输入盘点后的实际数量。实际库存不能低于已有预占数量。',transfer:'一次确认完成内部仓库调拨，来源仓库的预占库存不可调走。',ship:'将同时扣减实际库存与预占库存，并生成销售应收。',track:'仅追加本地模拟物流事件，不会调用承运商服务。',return:'可退数量扣除了所有未被拒绝的售后申请。',receiveReturn:'逐行确认：良品 + 报损 = 申请数量。只有良品会重新增加库存。',pay:'仅记录本地台账，不实际划转资金。退款还受原业务实际收付款额度限制。',password:'修改成功后所有旧会话失效，需要重新登录。'}
const masters=(kind:string)=>((props.lookups.masters||[]) as Row[]).filter(x=>x.kind===kind&&x.active).map(x=>({value:x.id,label:x.name}))
const products=computed(()=>((props.lookups.products||[]) as Row[]).filter(x=>x.active))
const productOptions=computed(()=>products.value.map(x=>({value:x.id,label:x.code+' · '+x.name})))
const fields=computed<Field[]>(()=>{
  const text=(key:string,name:string,required=true,type='text'):Field=>({key,name,required,type})
  const select=(key:string,name:string,options:Field['options']):Field=>({key,name,required:true,type:'select',options})
  const warehouse=select('warehouse_id','业务仓库',masters('WAREHOUSE'))
  switch(props.mode){
    case 'product':return [text('code','SKU 编码'),text('name','商品名称'),select('category','商品分类',masters('CATEGORY').map(x=>({value:x.label,label:x.label}))),text('spec','规格说明',false),select('unit','计量单位',masters('UNIT').map(x=>({value:x.label,label:x.label}))),text('purchase_price','参考采购价',true,'money'),text('sale_price','销售价',true,'money'),text('safety_stock','安全库存',true,'number'),text('active','启用状态',false,'switch')]
    case 'master':return [text('code','资料编码'),text('name','资料名称'),text('contact','联系人',false),text('phone','联系电话',false),text('notes','备注',false,'textarea'),text('active','启用状态',false,'switch')]
    case 'mapping':return [select('shop_id','所属店铺',masters('SHOP')),text('external_sku','平台 SKU'),select('product_id','内部商品',productOptions.value)]
    case 'user':return [...(props.context.id?[]:[text('username','登录账号')]),text('display_name','用户姓名'),select('role','业务角色',['ADMIN','SALES','OPERATOR','BUYER','WAREHOUSE','AFTER_SALES','FINANCE','VIEWER'].map(v=>({value:v,label:label(v)}))),text('password',props.context.id?'重置密码（留空保留）':'初始密码',!props.context.id,'password'),text('active','账号启用',false,'switch')]
    case 'purchase':return [select('supplier_id','供应商',masters('SUPPLIER')),warehouse,text('expected_date','预计到货日期',false,'date'),text('notes','采购备注',false,'textarea')]
    case 'order':case 'sync':return [select('shop_id','所属店铺',masters('SHOP')),select('customer_id','客户',masters('CUSTOMER')),warehouse,text('external_no','平台订单号'),text('address','收货地址',true,'textarea'),text('notes','订单备注',false)]
    case 'purchaseReturn':return [select('line_id','退货商品',(props.context.lines||[]).filter((l:Row)=>l.received>l.returned).map((l:Row)=>({value:l.id,label:l.product_name+' / 可退 '+(l.received-l.returned)}))),text('qty','退货数量',true,'number'),text('reason','退货原因',true,'textarea')]
    case 'count':return [warehouse,select('product_id','盘点商品',productOptions.value),text('qty','盘点后实际数量',true,'number'),text('reason','盘点原因',true,'textarea')]
    case 'transfer':return [warehouse,select('target_warehouse_id','目标仓库',masters('WAREHOUSE')),select('product_id','调拨商品',productOptions.value),text('qty','调拨数量',true,'number'),text('reason','调拨原因',true,'textarea')]
    case 'ship':return [select('channel_id','物流渠道',masters('CHANNEL')),text('tracking_no','物流单号')]
    case 'track':return [select('status','下一物流状态',[{value:props.context.status==='SHIPPED'?'IN_TRANSIT':'DELIVERED',label:props.context.status==='SHIPPED'?'运输中':'已签收'}]),text('description','物流事件说明',true,'textarea')]
    case 'return':return [...(props.context.order_id?[]:[select('order_id','原销售订单',sourceOrders.value.map(x=>({value:x.id,label:x.doc_no+' / '+x.customer_name})))]),text('reason','售后原因',true,'textarea')]
    case 'pay':return [text('amount','本次结算金额',true,'money'),select('method','结算方式',['BANK','PLATFORM','CASH'].map(v=>({value:v,label:label(v)}))),text('reference_no','银行/平台参考号',false),text('notes','备注',false,'textarea')]
    case 'password':return [text('old_password','原密码',true,'password'),text('password','新密码',true,'password')]
    default:return []
  }
})
const editableLines=computed(()=>['purchase','order','sync'].includes(props.mode))
const total=computed(()=>lines.value.reduce((sum,l)=>sum+(Number(l.qty)||0)*(Number(l.price)||0),0))
function addLine(){lines.value.push({product_id:undefined,external_sku:'',qty:1,price:0})}
function selectProduct(l:Row){const p=products.value.find(x=>x.id===l.product_id);if(p)l.price=props.mode==='purchase'?p.purchase_price:p.sale_price}
async function loadOrder(){if(!form.order_id)return;try{source.value=await api('/detail/orders/'+form.order_id);lines.value=source.value.lines.filter((l:Row)=>l.returnable>0).map((l:Row)=>({...l,line_id:l.id,qty:0,max:l.returnable}))}catch(e){error(e)}}
onMounted(async()=>{
  Object.assign(form,{active:true,kind:props.context.kind,purchase_price:0,sale_price:0,safety_stock:10,qty:1,role:'VIEWER',method:'BANK'},props.context.id?props.context:{})
  if(editableLines.value)addLine()
  if(props.mode==='receivePurchase')lines.value=props.context.lines.filter((l:Row)=>l.qty>l.received).map((l:Row)=>({...l,line_id:l.id,max:l.qty-l.received,qty:0}))
  if(props.mode==='receiveReturn')lines.value=props.context.lines.map((l:Row)=>({...l,line_id:l.id,good_qty:l.qty,damaged_qty:0}))
  if(props.mode==='count'||props.mode==='transfer'){form.warehouse_id=props.context.warehouse_id;form.product_id=props.context.product_id;if(props.mode==='count')form.qty=props.context.on_hand??0}
  if(props.mode==='track'){form.status=props.context.status==='SHIPPED'?'IN_TRANSIT':'DELIVERED';form.description=form.status==='IN_TRANSIT'?'包裹已到达中转中心':'收件人已签收'}
  if(props.mode==='pay')form.amount=Number(props.context.amount)-Number(props.context.paid)
  if(props.mode==='user')form.password=props.context.id?'':'123456'
  if(props.mode==='return'){
    if(props.context.order_id){form.order_id=props.context.order_id;await loadOrder()}
    else try{const r=await Promise.all([api('/orders?status=SHIPPED&size=100'),api('/orders?status=COMPLETED&size=100')]);sourceOrders.value=r.flatMap(x=>x.items)}catch(e){error(e)}
  }
})
async function save(){
  for(const f of fields.value){if(f.required&&(form[f.key]===undefined||form[f.key]===null||String(form[f.key]).trim()==='')){error(new Error('请填写'+f.name));return}}
  let path='',body:Row={...form},method='POST'
  if(editableLines.value){if(!lines.value.length){error(new Error('请添加商品明细'));return}body.lines=lines.value}
  switch(props.mode){
    case 'product':path='/products';break;case 'master':path='/masters';break;case 'mapping':path='/mappings';break;case 'user':path='/users';break;
    case 'purchase':path='/purchases';break;case 'order':path='/orders';break;case 'sync':path='/orders/sync';break;
    case 'receivePurchase':path='/purchases/'+props.context.id+'/receive';body={lines:lines.value.filter(l=>l.qty>0).map(l=>({line_id:l.line_id,qty:l.qty}))};break;
    case 'purchaseReturn':path='/purchases/'+props.context.id+'/return';break;
    case 'count':case 'transfer':path='/inventory/'+props.mode;break;
    case 'ship':case 'track':path='/shipments/'+props.context.id+'/'+props.mode;break;
    case 'return':path='/returns';body={order_id:form.order_id,reason:form.reason,lines:lines.value.filter(l=>l.qty>0).map(l=>({line_id:l.line_id,qty:l.qty}))};break;
    case 'receiveReturn':path='/returns/'+props.context.id+'/receive';body={lines:lines.value.map(l=>({line_id:l.line_id,good_qty:l.good_qty,damaged_qty:l.damaged_qty}))};break;
    case 'pay':path='/settlements/'+props.context.id+'/payments';break;case 'password':path='/auth/password';break;
  }
  if(['product','master','mapping','user'].includes(props.mode)&&props.context.id){path+='/'+props.context.id;method='PUT'}
  saving.value=true;try{await api(path,body,method,key);emit('saved')}catch(e){error(e)}finally{saving.value=false}
}
</script>
<template>
 <div class="workflow-form">
  <div class="form-heading"><span class="eyebrow">BUSINESS OPERATION</span><h2>{{titles[mode]}}</h2><p v-if="context.doc_no" class="mono muted">{{context.doc_no}}</p></div>
  <el-alert v-if="tips[mode]" :title="tips[mode]" type="info" :closable="false" show-icon class="form-tip"/>
  <el-form label-position="top" @submit.prevent="save">
   <div class="form-grid">
    <el-form-item v-for="f in fields" :key="f.key" :label="f.name" :required="f.required" :class="{'full-field':f.type==='textarea'}">
     <el-select v-if="f.type==='select'" v-model="form[f.key]" :aria-label="f.name" filterable :placeholder="'请选择'+f.name" @change="f.key==='order_id'&&loadOrder()"><el-option v-for="o in f.options" :key="o.value" :value="o.value" :label="o.label"/></el-select>
     <el-input-number v-else-if="f.type==='number'||f.type==='money'" v-model="form[f.key]" :aria-label="f.name" :min="0" :max="f.type==='money'?1000000000:100000000" :precision="f.type==='money'?2:0" controls-position="right"/>
     <el-switch v-else-if="f.type==='switch'" v-model="form[f.key]" active-text="启用" inactive-text="停用"/>
     <el-date-picker v-else-if="f.type==='date'" v-model="form[f.key]" :aria-label="f.name" type="date" value-format="YYYY-MM-DD" placeholder="选择日期"/>
     <el-input v-else v-model="form[f.key]" :aria-label="f.name" :type="f.type==='textarea'?'textarea':f.type==='password'?'password':'text'" :show-password="f.type==='password'" :rows="2" :maxlength="f.type==='textarea'?1000:f.type==='password'?72:160" :autocomplete="f.type==='password'?'new-password':'off'"/>
    </el-form-item>
   </div>
   <div v-if="editableLines" class="line-section">
    <div class="section-title"><h3>商品明细</h3><el-button text type="primary" @click="addLine">＋ 添加商品</el-button></div>
    <div class="line-header"><span>{{mode==='sync'?'平台 SKU':'商品 / SKU'}}</span><span>数量</span><span>单价</span><span/></div>
    <div v-for="(l,i) in lines" :key="i" class="line-grid">
     <el-input v-if="mode==='sync'" v-model="l.external_sku" placeholder="如 US-1（先查看SKU映射）"/>
     <el-select v-else v-model="l.product_id" aria-label="选择商品" filterable placeholder="选择商品" @change="selectProduct(l)"><el-option v-for="p in productOptions" :key="p.value" :label="p.label" :value="p.value"/></el-select>
     <el-input-number v-model="l.qty" :min="1" :max="100000000" :precision="0" controls-position="right"/>
     <el-input-number v-model="l.price" :min="0" :max="1000000000" :precision="2" controls-position="right"/>
     <el-button text type="danger" aria-label="删除商品行" @click="lines.splice(i,1)">×</el-button>
    </div>
    <div class="form-total">单据合计 <strong>{{money(total)}}</strong></div>
   </div>
   <div v-if="mode==='receivePurchase'||mode==='return'" class="line-section">
    <h3>{{mode==='return'?'退货商品':'本次收货明细'}}</h3>
    <div v-for="l in lines" :key="l.line_id" class="quantity-line"><div><strong>{{l.product_name}}</strong><p class="muted small">{{l.sku}} · {{mode==='return'?'可退':'剩余可收'}} {{l.max}} 件</p></div><el-input-number v-model="l.qty" :min="0" :max="l.max" :precision="0" controls-position="right"/></div>
    <el-empty v-if="!lines.length" :description="mode==='return'?'请选择有剩余可退数量的订单':'该采购单已收齐'" :image-size="60"/>
   </div>
   <div v-if="mode==='receiveReturn'" class="line-section"><h3>验收明细</h3><div v-for="l in lines" :key="l.line_id" class="inspection-line"><div><strong>{{l.product_name}}</strong><p class="muted small">申请 {{l.qty}} 件</p></div><label>良品<el-input-number v-model="l.good_qty" :min="0" :max="l.qty" :precision="0" controls-position="right"/></label><label>报损<el-input-number v-model="l.damaged_qty" :min="0" :max="l.qty" :precision="0" controls-position="right"/></label></div></div>
   <div class="form-footer"><el-button @click="emit('cancel')">取消</el-button><el-button type="primary" native-type="submit" :loading="saving">确认保存</el-button></div>
  </el-form>
 </div>
</template>
