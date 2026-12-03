export type Column={key:string,label:string,type?:'money'|'date'|'status'|'label'|'bool'}
export const columns:Record<string,Column[]>={
 products:[{key:'code',label:'SKU 编码'},{key:'name',label:'商品名称'},{key:'category',label:'分类'},{key:'spec',label:'规格'},{key:'unit',label:'单位'},{key:'purchase_price',label:'采购价',type:'money'},{key:'sale_price',label:'销售价',type:'money'},{key:'safety_stock',label:'安全库存'},{key:'active',label:'状态',type:'bool'}],
 masters:[{key:'code',label:'编码'},{key:'name',label:'名称'},{key:'contact',label:'联系人'},{key:'phone',label:'联系电话'},{key:'notes',label:'备注'},{key:'active',label:'状态',type:'bool'}],
 mappings:[{key:'shop_name',label:'所属店铺'},{key:'external_sku',label:'平台 SKU'},{key:'sku',label:'内部 SKU'},{key:'product_name',label:'商品名称'}],
 purchases:[{key:'doc_no',label:'采购单号'},{key:'supplier_name',label:'供应商'},{key:'warehouse_name',label:'入库仓库'},{key:'total',label:'采购金额',type:'money'},{key:'status',label:'状态',type:'status'},{key:'expected_date',label:'预计到货'},{key:'created_at',label:'创建时间',type:'date'}],
 orders:[{key:'doc_no',label:'销售单号'},{key:'shop_name',label:'店铺'},{key:'external_no',label:'平台订单号'},{key:'customer_name',label:'客户'},{key:'total',label:'订单金额',type:'money'},{key:'status',label:'履约状态',type:'status'},{key:'created_at',label:'创建时间',type:'date'}],
 inventory:[{key:'sku',label:'SKU 编码'},{key:'product_name',label:'商品名称'},{key:'warehouse_name',label:'仓库'},{key:'on_hand',label:'实际库存'},{key:'reserved',label:'预占库存'},{key:'available',label:'可用库存'},{key:'safety_stock',label:'安全库存'}],
 ledger:[{key:'source_no',label:'来源单号'},{key:'product_name',label:'商品'},{key:'warehouse_name',label:'仓库'},{key:'action',label:'业务动作',type:'label'},{key:'hand_delta',label:'实际变动'},{key:'reserved_delta',label:'预占变动'},{key:'after_hand',label:'变动后实际'},{key:'after_reserved',label:'变动后预占'},{key:'actor',label:'操作人'},{key:'created_at',label:'时间',type:'date'}],
 operations:[{key:'doc_no',label:'操作单号'},{key:'kind',label:'类型',type:'label'},{key:'product_name',label:'商品'},{key:'warehouse_name',label:'仓库'},{key:'target_warehouse_name',label:'目标仓库'},{key:'qty',label:'盘点数/调拨数'},{key:'reason',label:'原因'},{key:'created_at',label:'时间',type:'date'}],
 shipments:[{key:'doc_no',label:'发货单号'},{key:'order_no',label:'销售单号'},{key:'warehouse_name',label:'出库仓库'},{key:'status',label:'状态',type:'status'},{key:'channel_name',label:'物流渠道'},{key:'tracking_no',label:'物流单号'},{key:'order_total',label:'订单金额',type:'money'}],
 returns:[{key:'doc_no',label:'售后单号'},{key:'order_no',label:'原销售单'},{key:'customer_name',label:'客户'},{key:'reason',label:'申请原因'},{key:'amount',label:'退货金额',type:'money'},{key:'status',label:'状态',type:'status'},{key:'created_at',label:'申请时间',type:'date'}],
 settlements:[{key:'doc_no',label:'结算单号'},{key:'kind',label:'业务类型',type:'label'},{key:'source_no',label:'来源单据'},{key:'partner',label:'往来方'},{key:'amount',label:'应结金额',type:'money'},{key:'paid',label:'已结金额',type:'money'},{key:'outstanding',label:'未结金额',type:'money'},{key:'status',label:'状态',type:'status'}],
 users:[{key:'username',label:'账号'},{key:'display_name',label:'姓名'},{key:'role',label:'角色',type:'label'},{key:'active',label:'账号状态',type:'bool'}],
 audit:[{key:'created_at',label:'操作时间',type:'date'},{key:'actor',label:'操作人'},{key:'action',label:'动作'},{key:'object_type',label:'对象类型'},{key:'object_no',label:'关联单号'},{key:'detail',label:'操作说明'}]
}
export const statuses:Record<string,string[]>={purchases:['DRAFT','APPROVED','PARTIAL','RECEIVED','CANCELLED'],orders:['PENDING','APPROVED','PICKED','SHIPPED','COMPLETED','CANCELLED'],shipments:['PENDING','PICKED','SHIPPED','IN_TRANSIT','DELIVERED','CANCELLED'],returns:['REQUESTED','APPROVED','RECEIVED','REJECTED'],settlements:['OPEN','PARTIAL','SETTLED']}
export const pageMeta:Record<string,{title:string,sub:string,eyebrow:string}>={
 dashboard:{title:'经营工作台',sub:'从订单到库存，让每一步业务都有迹可循。',eyebrow:'WORKSPACE OVERVIEW'},
 catalog:{title:'基础资料',sub:'统一商品与业务档案，为每一张单据建立可靠的基础。',eyebrow:'MASTER DATA'},
 purchases:{title:'采购管理',sub:'从采购审核到分批入库，掌握每一笔到货与应付。',eyebrow:'PURCHASING'},
 orders:{title:'销售订单',sub:'统一管理平台订单、库存预占与履约进度。',eyebrow:'SALES & ORDERS'},
 inventory:{title:'库存仓储',sub:'实际库存 − 预占库存 = 可用库存。每一次变化都留有记录。',eyebrow:'INVENTORY'},
 shipments:{title:'发货与物流',sub:'确认拣货、出库发货，并通过模拟物流追踪交付进度。',eyebrow:'FULFILLMENT'},
 returns:{title:'售后服务',sub:'退货审批、良品验收与报损处理，完整追溯售后过程。',eyebrow:'AFTER SALES'},
 settlements:{title:'收支结算',sub:'区分业务发生与资金到账，跟进每一笔应收应付。',eyebrow:'SETTLEMENTS'},
 reports:{title:'报表分析',sub:'基于实际收货、发货与退货记录，观察业务表现。',eyebrow:'BUSINESS INSIGHTS'},
 system:{title:'系统管理',sub:'管理团队账号与角色，追溯关键业务操作。',eyebrow:'ADMINISTRATION'},
 learn:{title:'业务学习',sub:'跟着一张订单，从采购入库走到履约、售后与结算。',eyebrow:'LEARNING CENTER'}
}
