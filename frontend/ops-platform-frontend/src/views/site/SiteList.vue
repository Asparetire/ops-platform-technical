<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="loadData">
        <el-form-item label="站点名称"><el-input v-model="query.siteName" placeholder="名称" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="区域"><el-input v-model="query.region" placeholder="区域" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="启用" value="ACTIVE" /><el-option label="停用" value="INACTIVE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="table-toolbar">
        <span>站点列表</span>
        <el-button type="primary" :icon="Plus" @click="openCreate" v-if="authStore.hasPermission('site:create')">新增站点</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="siteCode" label="站点编号" width="140" />
        <el-table-column prop="siteName" label="站点名称" min-width="140" />
        <el-table-column prop="region" label="区域" width="90" />
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="managerName" label="负责人" width="90" />
        <el-table-column prop="managerPhone" label="电话" width="130" />
        <el-table-column prop="deviceCount" label="设备数" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.status === 'ACTIVE' ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)" v-if="authStore.hasPermission('site:update')">编辑</el-button>
            <el-button link :type="row.status === 'ACTIVE' ? 'warning' : 'success'" @click="toggleStatus(row)" v-if="authStore.hasPermission('site:update')">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
            <el-button link type="danger" @click="onDelete(row)" v-if="authStore.hasPermission('site:delete')">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑站点' : '新增站点'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="站点编号" prop="siteCode"><el-input v-model="form.siteCode" :disabled="!!editing.id" /></el-form-item>
        <el-form-item label="站点名称" prop="siteName"><el-input v-model="form.siteName" /></el-form-item>
        <el-form-item label="区域"><el-input v-model="form.region" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="form.managerName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.managerPhone" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" active-value="ACTIVE" inactive-value="INACTIVE" /></el-form-item>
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
import { pageSites, createSite, updateSite, deleteSite, toggleSiteStatus } from '@/api/site'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, siteName: '', region: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    const res: any = await pageSites(query)
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}
function onSearch() { query.page = 1; loadData() }
function onReset() { query.siteName = ''; query.region = ''; query.status = ''; onSearch() }

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const editing = reactive<any>({})
const form = reactive<any>({ siteCode: '', siteName: '', region: '', address: '', managerName: '', managerPhone: '', status: 'ACTIVE' })
const rules: FormRules = {
  siteCode: [{ required: true, message: '请输入站点编号', trigger: 'blur' }],
  siteName: [{ required: true, message: '请输入站点名称', trigger: 'blur' }]
}
function openCreate() {
  Object.assign(editing, {})
  Object.assign(form, { siteCode: '', siteName: '', region: '', address: '', managerName: '', managerPhone: '', status: 'ACTIVE' })
  dialogVisible.value = true
}
function openEdit(row: any) {
  Object.assign(editing, row)
  Object.assign(form, { siteCode: row.siteCode, siteName: row.siteName, region: row.region, address: row.address, managerName: row.managerName, managerPhone: row.managerPhone, status: row.status })
  dialogVisible.value = true
}
async function onSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (editing.id) await updateSite(editing.id, form)
      else await createSite(form)
      ElMessage.success('保存成功')
      dialogVisible.value = false
      loadData()
    } finally {
      saving.value = false
    }
  })
}
async function onDelete(row: any) {
  await ElMessageBox.confirm(`确认删除站点「${row.siteName}」?`, '提示', { type: 'warning' })
  await deleteSite(row.id)
  ElMessage.success('删除成功')
  loadData()
}
async function toggleStatus(row: any) {
  await toggleSiteStatus(row.id, row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')
  ElMessage.success('操作成功')
  loadData()
}

loadData()
</script>
