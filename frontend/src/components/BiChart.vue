<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { init, use } from 'echarts/core'
import type { EChartsType } from 'echarts/core'
import type { EChartsOption } from 'echarts'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, DataZoomComponent, AriaComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent, DataZoomComponent, AriaComponent, CanvasRenderer])
const props = defineProps<{ option: EChartsOption; label: string }>()
const emit = defineEmits<{ select: [index: number] }>()
const container = ref<HTMLDivElement>()
let chart: EChartsType | undefined
let observer: ResizeObserver | undefined
function render(option: EChartsOption) {
  chart?.setOption({ ...option, aria: { enabled: true, label: { description: props.label } } }, { notMerge: true })
}
onMounted(() => {
  chart = init(container.value!)
  render(props.option)
  chart.on('click', params => { if (params.componentType === 'series' && typeof params.dataIndex === 'number') emit('select', params.dataIndex) })
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(container.value!)
})
watch(() => props.option, render)
onBeforeUnmount(() => { observer?.disconnect(); chart?.dispose() })
</script>
<template><div ref="container" class="bi-chart" role="img" :aria-label="label" /></template>
