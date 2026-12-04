<script setup lang="ts">
import { computed } from 'vue'
import type { EChartsOption } from 'echarts'
import { money } from '../api'
import BiChart from './BiChart.vue'

const props = defineProps<{ points: { day: string; amount: number }[] }>()
const option = computed<EChartsOption>(() => ({
  animation: false,
  color: ['#0071e3'],
  textStyle: { fontFamily: 'Segoe UI, Microsoft YaHei, sans-serif', fontSize: 12, color: '#6e6e73' },
  grid: { top: 26, right: 14, bottom: 28, left: 12, containLabel: true },
  tooltip: { trigger: 'axis', renderMode: 'richText', confine: true, valueFormatter: value => money(value) },
  xAxis: { type: 'category', boundaryGap: false, data: props.points.map(point => point.day.slice(5)),
    axisTick: { show: false }, axisLine: { lineStyle: { color: '#e5e5e8' } }, axisLabel: { margin: 14 } },
  yAxis: { type: 'value', name: '销售额 / CNY', nameTextStyle: { align: 'left' },
    splitLine: { lineStyle: { type: 'dashed', color: '#efeff1' } } },
  series: [{ name: '发货销售额', type: 'line', data: props.points.map(point => Number(point.amount)),
    symbolSize: 6, lineStyle: { width: 2.4, color: '#0071e3' }, itemStyle: { color: '#0071e3' },
    areaStyle: { color: '#0071e309' } }]
}))
</script>
<template><BiChart class="overview-chart" :option="option" label="最近七天发货销售额趋势" /></template>
<style scoped>.overview-chart { width: 100%; height: 278px; }</style>
