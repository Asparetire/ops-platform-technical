<template>
  <div class="page-container" v-loading="loading">
    <el-page-header :title="'返回'" @back="$router.back()">
      <template #content><span class="page-header-title">设备详情 - {{ device.deviceName }}</span></template>
    </el-page-header>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>基础信息</template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="设备编号">{{ device.deviceCode }}</el-descriptions-item>
        <el-descriptions-item label="设备名称">{{ device.deviceName }}</el-descriptions-item>
        <el-descriptions-item label="设备类型">{{ device.deviceType }}</el-descriptions-item>
        <el-descriptions-item label="所属站点">{{ device.siteName }}</el-descriptions-item>
        <el-descriptions-item label="状态"><el-tag :type="statusTag(device.status)">{{ device.status }}</el-tag></el-descriptions-item>
        <el-descriptions-item label="厂商">{{ device.manufacturer }}</el-descriptions-item>
        <el-descriptions-item label="型号">{{ device.model }}</el-descriptions-item>
        <el-descriptions-item label="采购日期">{{ device.purchaseDate }}</el-descriptions-item>
        <el-descriptions-item label="责任人">{{ device.responsibleUserName || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>最新指标</template>
      <el-empty v-if="!metrics.length" description="暂无监控数据" />
      <el-row v-else :gutter="16">
        <el-col :span="6" v-for="m in metrics" :key="m.id">
          <el-card shadow="hover" class="metric-card">
            <div class="metric-type">{{ m.metricType }}</div>
            <div class="metric-value">{{ m.metricValue }} <span class="metric-unit">{{ m.unit }}</span></div>
            <div class="metric-time">{{ formatDateTime(m.collectTime) }}</div>
          </el-card>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>关联告警</template>
      <el-table :data="alarms" border stripe size="small">
        <el-table-column prop="alarmNo" label="告警编号" width="170" />
        <el-table-column prop="alarmLevel" label="等级" width="90"><template #default="{ row }"><el-tag :type="levelTag(row.alarmLevel)">{{ row.alarmLevel }}</el-tag></template></el-table-column>
        <el-table-column prop="status" label="状态" width="90"><template #default="{ row }"><el-tag :type="alarmStatusTag(row.status)">{{ row.status }}</el-tag></template></el-table-column>
        <el-table-column prop="alarmContent" label="内容" min-width="240" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="发生时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>关联工单</template>
      <el-table :data="workOrders" border stripe size="small">
        <el-table-column prop="orderNo" label="工单编号" width="170" />
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column prop="priority" label="优先级" width="90" />
        <el-table-column prop="createdAt" label="创建时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getDevice } from '@/api/device'
import { latestByDevice } from '@/api/metric'
import { pageAlarmRecords } from '@/api/alarm'
import { pageWorkOrders } from '@/api/workOrder'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const loading = ref(false)
const device = ref<any>({})
const metrics = ref<any[]>([])
const alarms = ref<any[]>([])
const workOrders = ref<any[]>([])

const statusTag = (v: string) => ({ NORMAL: 'success', ALARM: 'danger', REPAIRING: 'warning', DISABLED: 'info' } as any)[v] || 'info'
const levelTag = (v: string) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' } as any)[v] || 'info'
const alarmStatusTag = (v: string) => ({ UNHANDLED: 'danger', PROCESSING: 'warning', CLOSED: 'success' } as any)[v] || 'info'

async function load() {
  const id = Number(route.params.id)
  loading.value = true
  try {
    device.value = await getDevice(id)
    metrics.value = await latestByDevice(id)
    const a: any = await pageAlarmRecords({ page: 1, size: 10, deviceId: id })
    alarms.value = a.records
    const w: any = await pageWorkOrders({ page: 1, size: 10, deviceId: id })
    workOrders.value = w.records
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.page-header-title { font-size: 16px; font-weight: 600; }
.metric-card { text-align: center; }
.metric-type { font-size: 13px; color: #909399; }
.metric-value { font-size: 24px; font-weight: 600; color: #303133; margin: 6px 0; }
.metric-unit { font-size: 13px; color: #909399; }
.metric-time { font-size: 12px; color: #c0c4cc; }
</style>
