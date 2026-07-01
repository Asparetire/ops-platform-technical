<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="操作人"><el-input v-model="query.operatorName" placeholder="姓名/用户名" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="模块"><el-input v-model="query.moduleName" placeholder="模块" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="结果">
          <el-select v-model="query.resultStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="成功" value="SUCCESS" /><el-option label="失败" value="FAIL" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker v-model="timeRange" type="datetimerange" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column prop="moduleName" label="模块" width="120" />
        <el-table-column prop="actionName" label="操作" width="140" />
        <el-table-column prop="requestMethod" label="方法" width="80" />
        <el-table-column prop="requestUri" label="URI" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="IP" width="130" />
        <el-table-column prop="resultStatus" label="结果" width="80" align="center">
          <template #default="{ row }"><el-tag :type="row.resultStatus === 'SUCCESS' ? 'success' : 'danger'">{{ row.resultStatus }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="参数" width="80" fixed="right">
          <template #default="{ row }"><el-button link type="primary" @click="viewParams(row)">查看</el-button></template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[20, 50, 100]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="paramVisible" title="请求参数(已脱敏)" width="640px">
      <el-input :model-value="current.requestParams" type="textarea" :rows="12" readonly />
      <div v-if="current.errorMessage" style="margin-top: 12px">
        <div style="color: #f56c6c; margin-bottom: 4px">错误信息</div>
        <el-input :model-value="current.errorMessage" type="textarea" :rows="3" readonly />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { pageAuditLogs } from '@/api/audit'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const timeRange = ref<string[] | null>(null)
const query = reactive({ page: 1, size: 20, operatorName: '', moduleName: '', resultStatus: '', startTime: '', endTime: '' })
const paramVisible = ref(false)
const current = reactive<any>({})

async function loadData() {
  if (timeRange.value && timeRange.value.length === 2) { query.startTime = timeRange.value[0]; query.endTime = timeRange.value[1] }
  else { query.startTime = ''; query.endTime = '' }
  loading.value = true
  try { const res: any = await pageAuditLogs(query); list.value = res.records; total.value = res.total }
  finally { loading.value = false }
}
function onSearch() { query.page = 1; loadData() }
function onReset() { query.operatorName = ''; query.moduleName = ''; query.resultStatus = ''; timeRange.value = null; onSearch() }
function viewParams(row: any) { Object.assign(current, row); paramVisible.value = true }

loadData()
</script>
