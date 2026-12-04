<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Download, RotateCcw, SlidersHorizontal, TrendingUp, TrendingDown, Minus } from 'lucide-vue-next'
import type { EChartsOption } from 'echarts'
import { api, date, error, money } from '../api'
import type { Row } from '../api'
import { biParams, businessDate } from '../bi'
import type { BiFilters, BiOverview, BiTrend, BiRanking, BiPage, BiDetail } from '../bi'
import BiChart from './BiChart.vue'

const props = defineProps<{ lookups: Row }>()
const emit = defineEmits<{ detail: [row: { id: number }, resource: string] }>()
const range = ref<string[]>([businessDate(-29), businessDate()])
const filters = reactive<{ shop_id?: number; warehouse_id?: number; product_id?: number }>({})
const applied = ref<BiFilters>({ from: range.value[0]!, to: range.value[1]! })
const grain = ref('day'), loading = ref(false), detailLoading = ref(false), exporting = ref(false)
const failure = ref(''), detailFailure = ref('')
const overview = ref<BiOverview>(), trend = ref<BiTrend[]>([]), shops = ref<BiRanking[]>([]), products = ref<BiRanking[]>([])
const details = ref<BiPage>({ items: [], total: 0, page: 1, size: 15 })
const detailRange = ref<{ from: string; to: string }>(), page = ref(1), size = ref(15)
let sequence = 0, detailSequence = 0
const masters = (kind: string) => (props.lookups.masters || []).filter((m: Row) => m.kind === kind)
const current = computed(() => overview.value?.current)
const cards = computed(() => [
  { name: '净销售额', value: money(current.value?.net_sales), previous: money(overview.value?.previous.net_sales), change: overview.value?.net_sales_change, note: '发货销售额 − 验收退货额' },
  { name: '发货销售额', value: money(current.value?.gross_sales), previous: money(overview.value?.previous.gross_sales), change: overview.value?.gross_sales_change, note: '按发货日期归属' },
  { name: '发货订单数', value: String(current.value?.shipped_orders ?? 0), previous: String(overview.value?.previous.shipped_orders ?? 0), change: overview.value?.shipped_orders_change, note: `发货 ${current.value?.shipped_qty ?? 0} 件 · 按订单去重` },
  { name: '验收退货额', value: money(current.value?.sales_returns), previous: money(overview.value?.previous.sales_returns), change: overview.value?.sales_returns_change, note: `退货 ${current.value?.returned_qty ?? 0} 件 · 按验收日期归属` }
])
const detailFilters = computed(() => ({ ...applied.value, ...detailRange.value }))
const hasEvents = computed(() => trend.value.some(t => t.shipped_orders > 0 || t.returned_qty > 0))
const commonChart: EChartsOption = {
  animation: false, color: ['#0071e3', '#a1a1a6', '#1d1d1f'], textStyle: { fontFamily: 'Segoe UI, Microsoft YaHei, sans-serif', color: '#6e6e73', fontSize: 12 },
  tooltip: { trigger: 'axis', renderMode: 'richText', confine: true },
  grid: { top: 48, right: 24, bottom: 62, left: 18, containLabel: true },
  legend: { top: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 7, textStyle: { color: '#6e6e73', fontSize: 12 } },
  aria: { enabled: true }
}
const trendOption = computed<EChartsOption>(() => ({
  ...commonChart,
  xAxis: { type: 'category', data: trend.value.map(t => t.from.slice(5)), boundaryGap: false, axisLine: { lineStyle: { color: '#e5e5e8' } }, axisTick: { show: false } },
  yAxis: { type: 'value', name: '金额 / CNY', splitLine: { lineStyle: { color: '#efeff1', type: 'dashed' } } },
  dataZoom: [{ type: 'inside' }, { type: 'slider', height: 15, bottom: 8, borderColor: '#e5e5e8' }],
  series: [
    { name: '发货销售额', type: 'line', data: trend.value.map(t => Number(t.gross_sales)), symbolSize: 7 },
    { name: '验收退货额', type: 'line', data: trend.value.map(t => Number(t.sales_returns)), symbolSize: 7 },
    { name: '净销售额', type: 'line', data: trend.value.map(t => Number(t.net_sales)), symbolSize: 7 }
  ]
}))
const shopOption = computed<EChartsOption>(() => ({
  ...commonChart, color: ['#0071e3'], legend: { show: false },
  grid: { top: 24, right: 24, bottom: 35, left: 12, containLabel: true },
  xAxis: { type: 'value', name: 'CNY', splitLine: { lineStyle: { color: '#efeff1', type: 'dashed' } } },
  yAxis: { type: 'category', inverse: true, data: shops.value.map(s => s.name), axisLabel: { width: 100, overflow: 'truncate' }, axisLine: { show: false }, axisTick: { show: false } },
  dataZoom: shops.value.length > 6 ? [{ type: 'slider', yAxisIndex: 0, right: 0, width: 10, startValue: 0, endValue: 5 }] : [],
  series: [{ type: 'bar', name: '净销售额', data: shops.value.map(s => Number(s.net_sales)), barMaxWidth: 24, itemStyle: { borderRadius: 4 } }]
}))

function selected(): BiFilters | undefined {
  if (range.value?.length !== 2) { error(new Error('请选择完整日期区间')); return }
  const from = range.value[0]!, to = range.value[1]!
  const days = (Date.parse(to) - Date.parse(from)) / 86400000
  if (!Number.isFinite(days) || days < 0 || days >= 366) { error(new Error('日期区间最多366天，开始日期不能晚于结束日期')); return }
  return { from, to, ...filters }
}
async function loadAll(next: BiFilters = applied.value) {
  const token = ++sequence
  ++detailSequence
  loading.value = true; failure.value = ''; detailFailure.value = ''; detailLoading.value = false
  applied.value = { ...next }; page.value = 1; detailRange.value = undefined
  try {
    const [summary, points, shopRows, productRows, rows] = await Promise.all([
      api('/bi/overview?' + biParams(next)),
      api('/bi/sales/trend?' + biParams(next, { grain: grain.value })),
      api('/bi/sales/ranking?' + biParams(next, { dimension: 'shop' })),
      api('/bi/sales/ranking?' + biParams(next, { dimension: 'product' })),
      api('/bi/sales/details?' + biParams(next, { page: 1, size: size.value }))
    ])
    if (token !== sequence) return
    overview.value = summary; trend.value = points; shops.value = shopRows; products.value = productRows; details.value = rows
  } catch (e) {
    if (token !== sequence) return
    failure.value = e instanceof Error ? e.message : '分析数据加载失败'
    overview.value = undefined; trend.value = []; shops.value = []; products.value = []; details.value = { items: [], total: 0, page: 1, size: size.value }
  } finally { if (token === sequence) loading.value = false }
}
function query() { const next = selected(); if (next) loadAll(next) }
function reset() {
  range.value = [businessDate(-29), businessDate()]
  filters.shop_id = undefined; filters.warehouse_id = undefined; filters.product_id = undefined
  grain.value = 'day'; query()
}
async function loadDetails() {
  const token = ++detailSequence
  detailLoading.value = true; detailFailure.value = ''
  try {
    const rows: BiPage = await api('/bi/sales/details?' + biParams(detailFilters.value, { page: page.value, size: size.value }))
    if (token === detailSequence) details.value = rows
  } catch (e) {
    if (token === detailSequence) { detailFailure.value = e instanceof Error ? e.message : '明细加载失败'; details.value = { items: [], total: 0, page: page.value, size: size.value } }
  } finally { if (token === detailSequence) detailLoading.value = false }
}
function drillPeriod(index: number) {
  const point = trend.value[index]
  if (!point || loading.value) return
  detailRange.value = { from: point.from, to: point.to }; page.value = 1; loadDetails()
  document.getElementById('bi-details')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
function clearPeriod() { detailRange.value = undefined; page.value = 1; loadDetails() }
function selectPeriod(value: unknown) { value ? drillPeriod(trend.value.findIndex(t => t.from === value)) : clearPeriod() }
function drillDimension(kind: 'shop_id' | 'product_id', id: number) {
  if (loading.value) return
  // 图表下钻基于已应用条件；未点击查询的草稿筛选不混入分析结果。
  filters.shop_id = applied.value.shop_id; filters.warehouse_id = applied.value.warehouse_id; filters.product_id = applied.value.product_id
  filters[kind] = id; range.value = [applied.value.from, applied.value.to]
  loadAll({ ...applied.value, [kind]: id })
}
function openSource(row: BiDetail) { emit('detail', { id: row.source_id }, row.event_type === 'SALE' ? 'orders' : 'returns') }
async function exportDetails() {
  const exportedFilters = { ...detailFilters.value }
  exporting.value = true
  try {
    const response = await fetch('/api/bi/sales/export?' + biParams(exportedFilters), { credentials: 'same-origin' })
    if (!response.ok) {
      if (response.status === 401) window.dispatchEvent(new Event('erp-session-expired'))
      const body = await response.json(); throw new Error(body.message || '导出失败')
    }
    const url = URL.createObjectURL(await response.blob())
    const link = document.createElement('a'); link.href = url; link.download = `销售分析_${exportedFilters.from}_${exportedFilters.to}.csv`
    document.body.appendChild(link); link.click(); link.remove(); setTimeout(() => URL.revokeObjectURL(url), 1000)
  } catch (e) { error(e) } finally { exporting.value = false }
}
onMounted(() => loadAll())
onBeforeUnmount(() => { ++sequence; ++detailSequence })
defineExpose({ reload: () => loadAll() })
</script>

<template>
  <div class="sales-bi" :aria-busy="loading">
    <section class="panel bi-filter-panel">
      <div class="bi-section-header"><div><span class="eyebrow">ANALYSIS FILTERS</span><h2>选择分析范围</h2><p>统一查看销售、退货与商品表现。</p></div><SlidersHorizontal :size="22" /></div>
      <el-form label-position="top" class="bi-filters" @submit.prevent="query">
        <el-form-item label="分析日期"><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" /></el-form-item>
        <el-form-item label="店铺"><el-select v-model="filters.shop_id" aria-label="分析店铺" placeholder="全部店铺" filterable clearable><el-option v-for="s in masters('SHOP')" :key="s.id" :value="s.id" :label="s.name" /></el-select></el-form-item>
        <el-form-item label="仓库"><el-select v-model="filters.warehouse_id" aria-label="分析仓库" placeholder="全部仓库" filterable clearable><el-option v-for="w in masters('WAREHOUSE')" :key="w.id" :value="w.id" :label="w.name" /></el-select></el-form-item>
        <el-form-item label="商品"><el-select v-model="filters.product_id" aria-label="分析商品" placeholder="全部商品" filterable clearable><el-option v-for="p in lookups.products || []" :key="p.id" :value="p.id" :label="p.code + ' · ' + p.name" /></el-select></el-form-item>
        <div class="bi-filter-actions"><el-button type="primary" native-type="submit" :loading="loading">查询分析</el-button><el-button :disabled="loading" @click="reset"><RotateCcw :size="14" /> 重置</el-button></div>
      </el-form>
      <p class="bi-applied">已应用：{{ applied.from }} 至 {{ applied.to }} · {{ masters('SHOP').find((s: Row) => s.id === applied.shop_id)?.name || '全部店铺' }} · {{ masters('WAREHOUSE').find((w: Row) => w.id === applied.warehouse_id)?.name || '全部仓库' }} · {{ (lookups.products || []).find((p: Row) => p.id === applied.product_id)?.code || '全部商品' }}</p>
    </section>
    <el-alert v-if="failure" :title="failure" type="error" :closable="false" show-icon><el-button text @click="loadAll()">重新加载</el-button></el-alert>
    <template v-else>
      <div v-loading="loading" class="bi-metrics">
        <section v-for="(card, index) in cards" :key="card.name" :class="['panel', 'bi-metric', { accent: index === 0 }]">
          <span>{{ card.name }}</span><strong>{{ overview ? card.value : '—' }}</strong><p>{{ card.note }}</p>
          <div class="bi-comparison"><component :is="card.change == null || Number(card.change) === 0 ? Minus : Number(card.change) > 0 ? TrendingUp : TrendingDown" :size="13" /><span v-if="overview">{{ card.change == null ? '上期为 0，变化率不适用' : `较上期 ${Number(card.change) > 0 ? '+' : ''}${card.change}%` }}</span><span v-else>正在读取数据</span></div>
          <small v-if="overview">上期 {{ card.previous }}</small>
        </section>
      </div>
      <p v-if="overview" class="bi-comparison-note">对比上一个等长区间：{{ overview.previous_from }} 至 {{ overview.previous_to }}。变化率以 |上期值| 为分母；两期均为 0 时记为 0%。</p>
      <div class="bi-chart-grid" v-loading="loading">
        <section class="panel bi-trend-panel"><div class="section-title"><div><h3>销售趋势</h3><p>点击数据点查看该时段明细，也可在下方选择时段。</p></div><el-radio-group v-model="grain" size="small" aria-label="趋势粒度" :disabled="loading" @change="loadAll()"><el-radio-button value="day">日</el-radio-button><el-radio-button value="week">周</el-radio-button><el-radio-button value="month">月</el-radio-button></el-radio-group></div>
          <BiChart v-if="hasEvents" :option="trendOption" label="发货、退货与净销售额趋势图，点击数据点查看明细" @select="drillPeriod" /><el-empty v-else description="该区间暂无发货或验收退货" :image-size="70" class="bi-chart-empty" />
          <el-select v-if="hasEvents" placeholder="选择时段查看明细" aria-label="下钻时段" :model-value="detailRange?.from" clearable :disabled="loading" @change="selectPeriod"><el-option v-for="point in trend" :key="point.period" :value="point.from" :label="point.from === point.to ? point.from : `${point.from} 至 ${point.to}`" /></el-select>
        </section>
        <section class="panel"><div class="section-title"><div><h3>店铺净销售额</h3><p>前 20 名 · 点击柱条筛选该店铺</p></div></div><BiChart v-if="shops.length" :option="shopOption" label="店铺净销售额排行，点击柱条筛选店铺" @select="index => shops[index] && drillDimension('shop_id', shops[index]!.id)" /><el-empty v-else description="暂无店铺销售记录" :image-size="70" class="bi-chart-empty" /></section>
      </div>
      <section class="panel bi-ranking-panel" v-loading="loading"><div class="section-title"><div><h3>商品销售排行</h3><p>按净销售额排序 · 前 20 名 · 点击商品继续分析</p></div><span class="bi-badge">SKU INSIGHTS</span></div>
        <el-table :data="products" class="business-table" empty-text="该筛选下暂无商品记录"><el-table-column label="商品" min-width="210"><template #default="{ row }"><el-button link type="primary" :disabled="loading" @click="drillDimension('product_id', row.id)">{{ row.name }}</el-button><div class="muted small">{{ row.code }}</div></template></el-table-column><el-table-column prop="shipped_qty" label="发货数量" min-width="100" /><el-table-column prop="returned_qty" label="退货数量" min-width="100" /><el-table-column label="发货销售额" min-width="130" align="right"><template #default="{ row }">{{ money(row.gross_sales) }}</template></el-table-column><el-table-column label="验收退货额" min-width="130" align="right"><template #default="{ row }">{{ money(row.sales_returns) }}</template></el-table-column><el-table-column label="净销售额" min-width="130" align="right"><template #default="{ row }"><strong>{{ money(row.net_sales) }}</strong></template></el-table-column></el-table>
        <div v-if="shops.length" class="bi-shop-links"><span>按店铺分析</span><el-button v-for="shop in shops" :key="shop.id" link type="primary" :disabled="loading" @click="drillDimension('shop_id', shop.id)">{{ shop.name }}</el-button></div>
      </section>
      <section id="bi-details" class="panel bi-detail-panel"><div class="section-title"><div><h3>销售与退货明细</h3><p>{{ detailFilters.from }} 至 {{ detailFilters.to }} · 每行对应一条商品业务记录</p></div><div class="bi-detail-actions"><el-button v-if="detailRange" :disabled="loading" @click="clearPeriod">返回完整区间</el-button><el-button :loading="exporting" :disabled="loading || detailLoading || !!detailFailure" @click="exportDetails"><Download :size="14" /> 导出当前明细</el-button></div></div>
        <el-alert v-if="detailFailure" :title="detailFailure" type="error" :closable="false"><el-button text @click="loadDetails">重试明细</el-button></el-alert>
        <el-table :data="details.items" v-loading="loading || detailLoading" class="business-table" empty-text="该筛选下暂无发货或验收退货明细">
          <el-table-column label="业务时间" min-width="165"><template #default="{ row }">{{ date(row.event_time) }}</template></el-table-column>
          <el-table-column label="类型" width="100"><template #default="{ row }"><el-tag :type="row.event_type === 'SALE' ? 'primary' : 'warning'" size="small">{{ row.event_type === 'SALE' ? '发货' : '退货验收' }}</el-tag></template></el-table-column>
          <el-table-column label="净销售额" min-width="130" align="right"><template #default="{ row }">{{ money(row.net_sales) }}</template></el-table-column>
          <el-table-column prop="source_no" label="来源单号" min-width="205" /><el-table-column prop="shop_name" label="店铺" min-width="130" /><el-table-column prop="warehouse_name" label="仓库" min-width="130" /><el-table-column prop="sku" label="SKU" min-width="150" /><el-table-column prop="product_name" label="商品" min-width="170" /><el-table-column prop="shipped_qty" label="发货数" width="85" /><el-table-column prop="returned_qty" label="退货数" width="85" />
          <el-table-column label="发货销售额" min-width="130" align="right"><template #default="{ row }">{{ money(row.gross_sales) }}</template></el-table-column><el-table-column label="验收退货额" min-width="130" align="right"><template #default="{ row }">{{ money(row.sales_returns) }}</template></el-table-column>
          <el-table-column label="追溯" width="100" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openSource(row)">查看单据</el-button></template></el-table-column>
        </el-table>
        <div class="bi-pagination"><span class="muted small">共 {{ details.total }} 条商品业务记录</span><el-pagination v-model:current-page="page" v-model:page-size="size" :total="details.total" :page-sizes="[15, 30, 50]" :disabled="loading || detailLoading" layout="sizes, prev, pager, next" @current-change="loadDetails" @size-change="() => { page = 1; loadDetails() }" /></div>
      </section>
    </template>
    <details class="bi-methodology"><summary>指标口径与统计说明</summary><p>销售按发货日期、退货按验收日期统计，结束日期包含当天，业务日期采用北京时间。筛选商品后，金额与数量只统计所选商品，订单数按涉及该商品的发货订单去重。退货可来自更早的订单，因此区间净销售额可能为负数。此处反映业务销售与退货，不代表实际收款或毛利。</p></details>
  </div>
</template>

<style scoped>
.sales-bi { display: grid; gap: 22px; min-width: 0; }
.bi-section-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; margin-bottom: 23px; }
.bi-section-header h2 { margin: 7px 0 6px; color: var(--ink); font-size: 21px; letter-spacing: -.5px; }
.bi-section-header p { color: var(--muted); font-size: 12px; line-height: 1.7; }
.bi-section-header > svg { margin-top: 10px; color: #86868b; }
.bi-filters { display: grid; grid-template-columns: minmax(240px,1.4fr) repeat(3,minmax(120px,1fr)) auto; align-items: end; gap: 14px; }
.bi-filters :deep(.el-form-item) { margin-bottom: 0; min-width: 0; }
.bi-filters :deep(.el-form-item__label) { padding-bottom: 7px; color: #616166; font-size: 12px; }
.bi-filters :deep(.el-date-editor), .bi-filters :deep(.el-select) { width: 100%; min-width: 0; }
.bi-filter-actions { display: flex; align-items: center; gap: 8px; height: 38px; }
.bi-filter-actions .el-button { padding-left: 14px; padding-right: 14px; }
.bi-filter-actions .el-button + .el-button { margin-left: 0; }
.bi-applied { margin-top: 20px; padding-top: 15px; border-top: 1px solid var(--line-soft); color: var(--muted); font-size: 11px; line-height: 1.8; }
.bi-metrics { display: grid; grid-template-columns: repeat(4,minmax(0,1fr)); gap: 18px; }
.bi-metric { padding: 23px; }
.bi-metric.accent { border-color: #1d1d1f; background: #1d1d1f; color: #fff; }
.bi-metric > span { color: var(--muted); font-size: 12px; }
.bi-metric > strong { display: block; margin: 18px 0 11px; font-size: clamp(26px,2.2vw,36px); line-height: 1.15; letter-spacing: -1px; font-variant-numeric: tabular-nums; }
.bi-metric > p, .bi-metric > small { color: var(--muted); font-size: 11px; line-height: 1.7; }
.bi-comparison { display: flex; align-items: center; gap: 6px; min-height: 20px; margin-top: 19px; color: #515155; font-size: 11px; }
.bi-metric.accent > span, .bi-metric.accent > p, .bi-metric.accent > small, .bi-metric.accent .bi-comparison { color: #c4c4c8; }
.bi-comparison-note { margin-top: -9px; padding: 0 2px; color: var(--muted); font-size: 11px; line-height: 1.8; }
.bi-chart-grid { display: grid; grid-template-columns: minmax(0,1.5fr) minmax(0,1fr); gap: 22px; }
.bi-chart-grid > .panel { min-width: 0; }
.bi-chart { width: 100%; height: 320px; min-width: 0; }
.bi-chart-empty { height: 320px; }
.bi-trend-panel .section-title { flex-wrap: wrap; }
.bi-trend-panel > .el-select { max-width: 265px; margin-top: 12px; }
.bi-badge { color: var(--muted); font-size: 10px; letter-spacing: 1.5px; }
.bi-ranking-panel { min-width: 0; }
.bi-shop-links { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; margin-top: 18px; padding-top: 15px; border-top: 1px solid var(--line-soft); }
.bi-shop-links > span { margin-right: 5px; color: var(--muted); font-size: 12px; }
.bi-shop-links > .el-button { margin-left: 0; }
.bi-detail-panel { min-width: 0; scroll-margin-top: 85px; }
.bi-detail-panel .section-title { flex-wrap: wrap; }
.bi-detail-actions { display: flex; flex-wrap: wrap; gap: 9px; }
.bi-detail-actions .el-button + .el-button { margin-left: 0; }
.bi-pagination { display: flex; align-items: center; justify-content: space-between; gap: 18px; margin-top: 22px; }
.bi-methodology { padding: 2px 3px; color: var(--muted); }
.bi-methodology summary { width: fit-content; color: #515155; cursor: pointer; font-size: 12px; }
.bi-methodology p { margin-top: 12px; max-width: 1100px; color: var(--muted); font-size: 12px; line-height: 1.9; }
</style>
