<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="编号/名称" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="站点">
          <el-select v-model="query.siteId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="s in sites" :key="s.id" :label="s.siteName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.deviceType" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="t in deviceTypes" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="s in deviceStatuses" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="table-toolbar">
        <span>设备列表</span>
        <el-button type="primary" :icon="Plus" @click="openCreate" v-if="authStore.hasPermission('device:create')">新增设备</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="deviceCode" label="设备编号" width="130" />
        <el-table-column prop="deviceName" label="设备名称" min-width="130" />
        <el-table-column prop="deviceType" label="类型" width="90">
          <template #default="{ row }">{{ typeLabel(row.deviceType) }}</template>
        </el-table-column>
        <el-table-column prop="siteName" label="所属站点" min-width="120" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="manufacturer" label="厂商" width="110" />
        <el-table-column prop="model" label="型号" width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push(`/devices/${row.id}`)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)" v-if="authStore.hasPermission('device:update')">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)" v-if="authStore.hasPermission('device:delete')">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑设备' : '新增设备'" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="设备编号" prop="deviceCode"><el-input v-model="form.deviceCode" :disabled="!!editing.id" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="设备名称" prop="deviceName"><el-input v-model="form.deviceName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="类型" prop="deviceType">
            <el-select v-model="form.deviceType" style="width: 100%"><el-option v-for="t in deviceTypes" :key="t.value" :label="t.label" :value="t.value" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="所属站点" prop="siteId">
            <el-select v-model="form.siteId" filterable style="width: 100%"><el-option v-for="s in sites" :key="s.id" :label="s.siteName" :value="s.id" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="厂商"><el-input v-model="form.manufacturer" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="型号"><el-input v-model="form.model" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="采购日期"><el-date-picker v-model="form.purchaseDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status">
            <el-select v-model="form.status" style="width: 100%"><el-option v-for="s in deviceStatuses" :key="s.value" :label="s.label" :value="s.value" /></el-select>
          </el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { pageDevices, createDevice, updateDevice, deleteDevice } from '@/api/device'
import { listAllSites } from '@/api/site'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const deviceTypes = [
  { label: '服务器', value: 'SERVER' }, { label: '交换机', value: 'SWITCH' },
  { label: '传感器', value: 'SENSOR' }, { label: '电力设备', value: 'POWER' }, { label: '网络设备', value: 'NETWORK' }
]
const deviceStatuses = [
  { label: '正常', value: 'NORMAL' }, { label: '告警', value: 'ALARM' },
  { label: '维修中', value: 'REPAIRING' }, { label: '停用', value: 'DISABLED' }
]
const typeLabel = (v: string) => deviceTypes.find(t => t.value === v)?.label || v
const statusLabel = (v: string) => deviceStatuses.find(s => s.value === v)?.label || v
const statusTag = (v: string) => ({ NORMAL: 'success', ALARM: 'danger', REPAIRING: 'warning', DISABLED: 'info' } as any)[v] || 'info'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const sites = ref<any[]>([])
const query = reactive({ page: 1, size: 10, keyword: '', siteId: undefined as number | undefined, deviceType: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    const res: any = await pageDevices(query)
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}
async function loadSites() { sites.value = await listAllSites() }
function onSearch() { query.page = 1; loadData() }
function onReset() { query.keyword = ''; query.siteId = undefined; query.deviceType = ''; query.status = ''; onSearch() }

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const editing = reactive<any>({})
const form = reactive<any>({ deviceCode: '', deviceName: '', deviceType: 'SERVER', siteId: undefined, status: 'NORMAL', manufacturer: '', model: '', purchaseDate: '', responsibleUserId: undefined })
const rules: FormRules = {
  deviceCode: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  siteId: [{ required: true, message: '请选择站点', trigger: 'change' }]
}
function openCreate() {
  Object.assign(editing, {})
  Object.assign(form, { deviceCode: '', deviceName: '', deviceType: 'SERVER', siteId: undefined, status: 'NORMAL', manufacturer: '', model: '', purchaseDate: '', responsibleUserId: undefined })
  dialogVisible.value = true
}
function openEdit(row: any) {
  Object.assign(editing, row)
  Object.assign(form, { deviceCode: row.deviceCode, deviceName: row.deviceName, deviceType: row.deviceType, siteId: row.siteId, status: row.status, manufacturer: row.manufacturer, model: row.model, purchaseDate: row.purchaseDate, responsibleUserId: row.responsibleUserId })
  dialogVisible.value = true
}
async function onSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (editing.id) await updateDevice(editing.id, form)
      else await createDevice(form)
      ElMessage.success('保存成功')
      dialogVisible.value = false
      loadData()
    } finally {
      saving.value = false
    }
  })
}
async function onDelete(row: any) {
  await ElMessageBox.confirm(`确认删除设备「${row.deviceName}」?`, '提示', { type: 'warning' })
  await deleteDevice(row.id)
  ElMessage.success('删除成功')
  loadData()
}

loadSites()
loadData()
</script>
