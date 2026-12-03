<script setup lang="ts">
import { Package,ShoppingCart,ClipboardCheck,Truck,Undo2,Wallet,ArrowRight,Lightbulb } from 'lucide-vue-next'
defineEmits<{navigate:[page:string]}>()
const steps=[{icon:ShoppingCart,title:'01 · 采购备货',desc:'创建采购单并审核。采购单代表订货意向，此时库存和应付都不变化。',page:'purchases'},{icon:Package,title:'02 · 到货入库',desc:'仓库按实际到货数量收货，可分批完成。实际库存增加，同时生成本批采购应付。',page:'purchases'},{icon:ClipboardCheck,title:'03 · 订单审核',desc:'建单或模拟同步订单。审核成功后预占库存；库存不足则整单审核失败。',page:'orders'},{icon:Truck,title:'04 · 拣货发货',desc:'确认拣货后填写物流单号。发货时同时扣减实际、预占库存，并生成销售应收。',page:'shipments'},{icon:Undo2,title:'05 · 售后退货',desc:'对已发货订单申请售后。批准后验收，良品入库、坏品报损，并形成客户退款应付。',page:'returns'},{icon:Wallet,title:'06 · 收付款核对',desc:'财务按实际到账情况登记。业务发生和资金到账是两个时间点，支持部分结算。',page:'settlements'}]
</script>
<template>
 <div class="learning-banner"><div><span class="eyebrow">LEARN BY DOING</span><h2>让业务，在操作中变得清楚。</h2><p>先完成一条流程，再观察每一次库存与金额的变化。</p></div><div class="learning-symbol"><Package :size="58" :stroke-width="1.1"/></div></div>
 <div class="learning-grid"><button v-for="s in steps" :key="s.title" class="learning-card" @click="$emit('navigate',s.page)"><component :is="s.icon" :size="25" :stroke-width="1.4"/><h3>{{s.title}}</h3><p>{{s.desc}}</p><span>前往操作 <ArrowRight :size="15"/></span></button></div>
 <div class="panel concept-panel"><div class="section-title"><h3><Lightbulb :size="19"/> 三个需要记住的业务概念</h3></div><div class="concept-grid"><article><span>库存不是一个数字</span><h3>实际 − 预占 = 可用</h3><p>有100件、审核订单占3件后，实际仍是100，预占3，可用97。发货后实际97，预占0，可用仍是97。</p></article><article><span>审核不等于发货</span><h3>预占 → 拣货 → 出库</h3><p>预占保障订单有货可发。发货前取消释放预占；发货后走售后。已预占的货不能被调拨或盘点掉。</p></article><article><span>销售不等于收款</span><h3>应收应付 ≠ 资金到账</h3><p>本系统发货形成应收、收货形成应付；收到或付出款项后再登记。退货事实与退款动作也分别记录。</p></article></div></div>
 <div class="panel practice-panel"><h3>建议练习顺序</h3><ol><li>用采购专员角色创建一张采购10件的单据并审核。</li><li>切换仓管角色，先收4件、再收6件，查看库存流水和两张应付。</li><li>创建购买3件的销售订单，审核后观察预占库存；再试一次取消。</li><li>重新建单，完成审核、拣货、发货、模拟运输和签收。</li><li>登记销售收款，申请退回1件，验收后登记退款。</li><li>尝试超额收货、超卖和未收款退款，观察系统怎样拒绝错误操作。</li></ol><p class="muted">角色账号由管理员在系统管理中创建；系统启动不会自动生成业务资料或订单。</p></div>
</template>
