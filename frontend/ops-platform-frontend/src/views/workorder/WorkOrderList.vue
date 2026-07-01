<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="编号/标题" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="s in statuses" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="query.priority" placeholder="全部" clearable style="width: 120px">
            <el-option label="低" value="LOW" /><el-option label="中" value="MEDIUM" /><el-option label="高" value="HIGH" /><el-option label="紧急" value="URGENT" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
          <el-button type="success" :icon="Plus" @click="openCreate" v-if="authStore.hasPermission('workorder:create')">创建工单</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="orderNo" label="工单编号" width="170" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="deviceName" label="设备" width="130" />
        <el-table-column prop="priority" label="优先级" width="90" align="center">
          <template #default="{ row }"><el-tag :type="priorityTag(row.priority)">{{ priorityLabel(row.priority) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110" align="center">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="assigneeName" label="处理人" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }"><el-button link type="primary" @click="$router.push(`/work-orders/${row.id}`)">详情</el-button></template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="创建工单" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="设备" prop="deviceId">
          <el-select v-model="form.deviceId" filterable style="width: 100%"><el-option v-for="d in devices" :key="d.id" :label="d.deviceName" :value="d.id" /></el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width: 100%"><el-option label="低" value="LOW" /><el-option label="中" value="MEDIUM" /><el-option label="高" value="HIGH" /><el-option label="紧急" value="URGENT" /></el-select>
        </el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { pageWorkOrders, createWorkOrder } from '@/api/workOrder'
import { listAllDevices } from '@/api/device'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const router = useRouter()
const statuses = [
  { label: '待派单', value: 'PENDING_ASSIGN' }, { label: '处理中', value: 'PROCESSING' },
  { label: '待审核', value: 'PENDING_REVIEW' }, { label: '已关闭', value: 'CLOSED' }, { label: '已取消', value: 'CANCELLED' }
]
const priorityLabel = (v: string) => ({ LOW: '低', MEDIUM: '中', HIGH: '高', URGENT: '紧急' } as any)[v] || v
const priorityTag = (v: string) => ({ LOW: 'info', MEDIUM: '', HIGH: 'warning', URGENT: 'danger' } as any)[v] || 'info'
const statusLabel = (v: string) => statuses.find(s => s.value === v)?.label || v
const statusTag = (v: string) => ({ PENDING_ASSIGN: 'warning', PROCESSING: '', PENDING_REVIEW: 'warning', CLOSED: 'success', CANCELLED: 'info' } as any)[v] || 'info'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const devices = ref<any[]>([])
const query = reactive({ page: 1, size: 10, keyword: '', status: '', priority: '' })

async function loadData() {
  loading.value = true
  try { const res: any = await pageWorkOrders(query); list.value = res.records; total.value = res.total }
  finally { loading.value = false }
}
async function loadDevices() { devices.value = await listAllDevices() }
function onSearch() { query.page = 1; loadData() }
function onReset() { query.keyword = ''; query.status = ''; query.priority = ''; onSearch() }

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ deviceId: undefined as number | undefined, title: '', priority: 'MEDIUM', description: '' })
const rules: FormRules = {
  deviceId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }]
}
function openCreate() { Object.assign(form, { deviceId: undefined, title: '', priority: 'MEDIUM', description: '' }); dialogVisible.value = true }
async function onSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const id: any = await createWorkOrder(form)
      ElMessage.success('工单已创建')
      dialogVisible.value = false
      router.push(`/work-orders/${id}`)
    } finally { saving.value = false }
  })
}

loadDevices()
loadData()
</script>
