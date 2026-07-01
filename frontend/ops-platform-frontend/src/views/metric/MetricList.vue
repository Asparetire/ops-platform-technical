<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="设备">
          <el-select v-model="query.deviceId" placeholder="全部" clearable filterable style="width: 200px">
            <el-option v-for="d in devices" :key="d.id" :label="d.deviceName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="指标">
          <el-select v-model="query.metricType" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="m in metricTypes" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker v-model="timeRange" type="datetimerange" value-format="YYYY-MM-DDTHH:mm:ss" start-placeholder="开始" end-placeholder="结束" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
          <el-button type="success" :icon="MagicStick" :loading="generating" @click="onGenerate" v-if="authStore.hasPermission('metric:generate')">生成监控数据</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="deviceName" label="设备" min-width="130" />
        <el-table-column prop="metricType" label="指标" width="140" />
        <el-table-column prop="metricValue" label="值" width="100" align="right">
          <template #default="{ row }"><span :style="{ color: valueColor(row) }">{{ row.metricValue }} {{ row.unit }}</span></template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="collectTime" label="采集时间" width="170"><template #default="{ row }">{{ formatDateTime(row.collectTime) }}</template></el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[20, 50, 100]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Search, Refresh, MagicStick } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { pageMetrics, generateMetrics } from '@/api/metric'
import { listAllDevices } from '@/api/device'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const metricTypes = ['cpu_usage', 'memory_usage', 'disk_usage', 'temperature', 'voltage', 'packet_loss']
const loading = ref(false)
const generating = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const devices = ref<any[]>([])
const timeRange = ref<string[] | null>(null)
const query = reactive({ page: 1, size: 20, deviceId: undefined as number | undefined, metricType: '', startTime: '', endTime: '' })

async function loadData() {
  if (timeRange.value && timeRange.value.length === 2) {
    query.startTime = timeRange.value[0]
    query.endTime = timeRange.value[1]
  } else {
    query.startTime = ''; query.endTime = ''
  }
  loading.value = true
  try {
    const res: any = await pageMetrics(query)
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}
async function loadDevices() { devices.value = await listAllDevices() }
function onSearch() { query.page = 1; loadData() }
function onReset() { query.deviceId = undefined; query.metricType = ''; timeRange.value = null; onSearch() }
async function onGenerate() {
  generating.value = true
  try {
    const res: any = await generateMetrics()
    ElMessage.success(`已生成 ${res.generated} 条监控数据`)
    loadData()
  } finally {
    generating.value = false
  }
}
function valueColor(row: any) {
  const v = Number(row.metricValue)
  const t = row.metricType
  if (t === 'cpu_usage' && v > 85) return '#f56c6c'
  if (t === 'temperature' && v > 75) return '#f56c6c'
  if (t === 'packet_loss' && v > 5) return '#f56c6c'
  if (t === 'voltage' && v < 190) return '#f56c6c'
  return '#303133'
}

loadDevices()
loadData()
</script>
