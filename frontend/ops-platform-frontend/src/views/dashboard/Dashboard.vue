<template>
  <div class="page-container">
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="14">
        <el-card shadow="never">
          <template #header>近 7 日告警趋势</template>
          <div ref="trendRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="never">
          <template #header>设备状态分布</template>
          <div ref="deviceStatusRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>设备类型分布</template>
          <div ref="deviceTypeRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>工单状态分布</template>
          <div ref="workOrderRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>站点告警排行 TOP 10</template>
          <div ref="siteRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getSummary, getAlarmTrend, getDeviceStatus, getDeviceType, getWorkOrderStatus, getSiteAlarmRanking } from '@/api/dashboard'

const trendRef = ref<HTMLElement>()
const deviceStatusRef = ref<HTMLElement>()
const deviceTypeRef = ref<HTMLElement>()
const workOrderRef = ref<HTMLElement>()
const siteRef = ref<HTMLElement>()
const charts: echarts.ECharts[] = []

const cards = ref([
  { label: '设备总数', value: 0, color: '#409eff' },
  { label: '告警设备', value: 0, color: '#f56c6c' },
  { label: '今日新增告警', value: 0, color: '#e6a23c' },
  { label: '未处理告警', value: 0, color: '#f56c6c' },
  { label: '待处理工单', value: 0, color: '#e6a23c' },
  { label: '今日完成工单', value: 0, color: '#67c23a' },
  { label: '正常设备', value: 0, color: '#67c23a' },
  { label: '维修中设备', value: 0, color: '#909399' }
])

const deviceStatusColor: Record<string, string> = { NORMAL: '#67c23a', ALARM: '#f56c6c', REPAIRING: '#e6a23c', DISABLED: '#909399' }
const workOrderColor: Record<string, string> = { PENDING_ASSIGN: '#e6a23c', PROCESSING: '#409eff', PENDING_REVIEW: '#9254de', CLOSED: '#67c23a', CANCELLED: '#909399' }

function initChart(el: HTMLElement | undefined): echarts.ECharts | null {
  if (!el) return null
  const c = echarts.init(el)
  charts.push(c)
  return c
}

async function loadSummary() {
  const s: any = await getSummary()
  cards.value[0].value = s.deviceTotal
  cards.value[1].value = s.deviceAlarm
  cards.value[2].value = s.todayAlarms
  cards.value[3].value = s.unhandledAlarms
  cards.value[4].value = s.pendingWorkOrders
  cards.value[5].value = s.finishedWorkOrdersToday
  cards.value[6].value = s.deviceNormal
  cards.value[7].value = s.deviceRepairing
}

async function loadTrend() {
  const data: any = await getAlarmTrend()
  const c = initChart(trendRef.value)
  if (!c) return
  const days = [...new Set(data.map((d: any) => d.day))]
  const levels = ['INFO', 'WARNING', 'CRITICAL']
  const series = levels.map(level => ({
    name: level, type: 'line', smooth: true, areaStyle: { opacity: 0.1 },
    data: days.map((day: any) => data.filter((d: any) => d.day === day && d.level === level).reduce((s: number, d: any) => s + Number(d.cnt), 0))
  }))
  c.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: levels, bottom: 0 },
    grid: { left: 40, right: 20, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: days },
    yAxis: { type: 'value' },
    series
  })
}

async function loadDeviceStatus() {
  const data: any = await getDeviceStatus()
  const c = initChart(deviceStatusRef.value)
  if (!c) return
  c.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
      data: data.map((d: any) => ({ name: d.status, value: Number(d.cnt), itemStyle: { color: deviceStatusColor[d.status] } }))
    }]
  })
}

async function loadDeviceType() {
  const data: any = await getDeviceType()
  const c = initChart(deviceTypeRef.value)
  if (!c) return
  c.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: data.map((d: any) => d.deviceType) },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', data: data.map((d: any) => Number(d.cnt)), itemStyle: { color: '#409eff' } }]
  })
}

async function loadWorkOrderStatus() {
  const data: any = await getWorkOrderStatus()
  const c = initChart(workOrderRef.value)
  if (!c) return
  c.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: '60%', center: ['50%', '45%'],
      data: data.map((d: any) => ({ name: d.status, value: Number(d.cnt), itemStyle: { color: workOrderColor[d.status] } }))
    }]
  })
}

async function loadSiteRanking() {
  const data: any = await getSiteAlarmRanking()
  const c = initChart(siteRef.value)
  if (!c) return
  const sorted = [...data].reverse()
  c.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 120, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: sorted.map((d: any) => d.siteName) },
    series: [{ type: 'bar', data: sorted.map((d: any) => Number(d.cnt)), itemStyle: { color: '#f56c6c' } }]
  })
}

function onResize() { charts.forEach(c => c.resize()) }

onMounted(async () => {
  await nextTick()
  await Promise.all([loadSummary(), loadTrend(), loadDeviceStatus(), loadDeviceType(), loadWorkOrderStatus(), loadSiteRanking()])
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  charts.forEach(c => c.dispose())
})
</script>

<style scoped>
.stat-row .el-card { margin-bottom: 0; }
</style>
