<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="用户名"><el-input v-model="query.username" placeholder="用户名" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="query.realName" placeholder="姓名" clearable @keyup.enter="onSearch" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.roleCode" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.roleCode" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
          <el-button type="success" :icon="Plus" @click="openCreate" v-if="authStore.hasPermission('user:manage')">新增用户</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column label="角色" min-width="160">
          <template #default="{ row }"><el-tag v-for="r in row.roles" :key="r.id" size="small" style="margin-right: 4px">{{ r.roleName }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="phone" label="手机" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)" v-if="authStore.hasPermission('user:manage')">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)" v-if="authStore.hasPermission('user:manage')">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
            <el-button link type="primary" @click="onResetPwd(row)" v-if="authStore.hasPermission('user:manage')">重置密码</el-button>
            <el-button link type="danger" @click="onDelete(row)" v-if="authStore.hasPermission('user:manage')">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑用户' : '新增用户'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="用户名" prop="username"><el-input v-model="form.username" :disabled="!!editing.id" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item :label="editing.id ? '新密码' : '密码'" v-if="!editing.id || changePwd">
            <el-input v-model="form.password" type="password" show-password :placeholder="editing.id ? '留空则不修改' : '默认 123456'" />
          </el-form-item></el-col>
          <el-col :span="12" v-if="editing.id"><el-form-item label="修改密码"><el-switch v-model="changePwd" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple filterable style="width: 100%">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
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
import { pageUsers, createUser, updateUser, deleteUser, toggleUserStatus, resetPassword, listRoles } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const roles = ref<any[]>([])
const query = reactive({ page: 1, size: 10, username: '', realName: '', status: undefined as number | undefined, roleCode: '' })

async function loadData() {
  loading.value = true
  try { const res: any = await pageUsers(query); list.value = res.records; total.value = res.total }
  finally { loading.value = false }
}
async function loadRoles() { roles.value = await listRoles() }
function onSearch() { query.page = 1; loadData() }
function onReset() { query.username = ''; query.realName = ''; query.roleCode = ''; onSearch() }

const dialogVisible = ref(false)
const saving = ref(false)
const changePwd = ref(false)
const formRef = ref<FormInstance>()
const editing = reactive<any>({})
const form = reactive<any>({ username: '', password: '', realName: '', phone: '', email: '', status: 1, roleIds: [] as number[] })
const rules: FormRules = { username: [{ required: true, message: '请输入用户名', trigger: 'blur' }] }
function openCreate() {
  Object.assign(editing, {}); changePwd.value = false
  Object.assign(form, { username: '', password: '', realName: '', phone: '', email: '', status: 1, roleIds: [] })
  dialogVisible.value = true
}
function openEdit(row: any) {
  Object.assign(editing, row); changePwd.value = false
  Object.assign(form, { username: row.username, password: '', realName: row.realName, phone: row.phone, email: row.email, status: row.status, roleIds: (row.roles || []).map((r: any) => r.id) })
  dialogVisible.value = true
}
async function onSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { ...form }
      if (editing.id && !changePwd) delete (payload as any).password
      if (editing.id) await updateUser(editing.id, payload)
      else await createUser(payload)
      ElMessage.success('保存成功')
      dialogVisible.value = false
      loadData()
    } finally { saving.value = false }
  })
}
async function onDelete(row: any) {
  await ElMessageBox.confirm(`确认删除用户「${row.username}」?`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('删除成功')
  loadData()
}
async function toggleStatus(row: any) {
  await toggleUserStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('操作成功')
  loadData()
}
async function onResetPwd(row: any) {
  await ElMessageBox.confirm(`确认将用户「${row.username}」密码重置为 123456?`, '提示', { type: 'warning' })
  await resetPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}

loadRoles()
loadData()
</script>
