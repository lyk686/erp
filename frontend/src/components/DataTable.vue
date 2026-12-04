<script setup lang="ts">
import { money,date,label,tone } from '../api'
import type { Row } from '../api'
import type { Column } from '../config'
import { Inbox } from 'lucide-vue-next'
defineProps<{rows:Row[],columns:Column[],loading?:boolean,actions?:boolean,maxHeight?:string}>()
defineEmits<{detail:[row:Row]}>()
</script>
<template>
  <el-table :data="rows" v-loading="loading" :max-height="maxHeight" class="business-table" @row-dblclick="(r:Row)=>$emit('detail',r)">
    <template #empty><div class="table-empty"><Inbox :size="30" :stroke-width="1.2"/><strong>{{loading?'正在加载…':'暂无符合条件的记录'}}</strong><p v-if="!loading">可以调整筛选条件后重试。</p></div></template>
    <el-table-column v-for="c in columns" :key="c.key" :prop="c.key" :label="c.label" :align="c.type==='money'?'right':undefined" :min-width="c.key.includes('no')||c.key==='code'?195:c.key==='detail'?300:c.key==='created_at'?180:125" show-overflow-tooltip>
      <template #default="{row}">
        <el-tag v-if="c.type==='status'" :type="tone(row[c.key])" effect="light" round>{{ c.key==='status'&&row[c.key]==='PENDING'&&row.order_id?'待拣货':label(row[c.key]) }}</el-tag>
        <span v-else-if="c.type==='bool'" :class="['availability',row[c.key]?'enabled':'disabled']"><i/>{{row[c.key]?'已启用':'已停用'}}</span>
        <span v-else-if="c.type==='money'" class="numeric">{{money(row[c.key])}}</span>
        <span v-else-if="c.type==='date'" class="muted small">{{date(row[c.key])}}</span>
        <span v-else-if="c.type==='label'">{{label(row[c.key])}}</span>
        <span v-else :class="{'mono':c.key.includes('no')||['code','sku','external_sku'].includes(c.key),'stock-warning':c.key==='available'&&row.available<row.safety_stock}">{{row[c.key]??'—'}}</span>
      </template>
    </el-table-column>
    <el-table-column v-if="actions" label="操作" width="112" fixed="right"><template #default="{row}"><el-button link type="primary" @click="$emit('detail',row)">{{['code','external_sku','username'].some(k=>row[k]!==undefined)&&!row.doc_no?'编辑':'查看详情'}}</el-button></template></el-table-column>
  </el-table>
</template>
