<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="table-toolbar">
        <span>告警规则</span>
        <el-button type="primary" :icon="Plus" @click="openCreate" v-if="authStore.hasPermission('alarm:rule:manage')">新增规则</el-button>
      </div>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="ruleName" label="规则名称" min-width="160" />
        <el-table-column prop="deviceType" label="设备类型" width="100" />
        <el-table-column prop="metricType" label="指标" width="130" />
        <el-table-column label="条件" width="120">
          <template #default="{ row }">{{ row.operator }} {{ row.threshold }}</template>
        </el-table-column>
        <el-table-column prop="alarmLevel" label="等级" width="90" align="center">
          <template #default="{ row }"><el-tag :type="levelTag(row.alarmLevel)">{{ row.alarmLevel }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="启用" width="80" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled === 1" @change="(v: boolean | string | number) => toggle(row, v)" :disabled="!authStore.hasPermission('alarm:rule:manage')" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)" v-if="authStore.hasPermission('alarm:rule:manage')">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)" v-if="authStore.hasPermission('alarm:rule:manage')">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑规则' : '新增规则'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="规则名称" prop="ruleName"><el-input v-model="form.ruleName" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="设备类型" prop="deviceType">
            <el-select v-model="form.deviceType" style="width:100%"><el-option v-for="t in deviceTypes" :key="t" :label="t" :value="t" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="指标" prop="metricType">
            <el-select v-model="form.metricType" style="width:100%"><el-option v-for="m in metricTypes" :key="m" :label="m" :value="m" /></el-select>
          </el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="运算符" prop="operator">
            <el-select v-model="form.operator" style="width:100%"><el-option v-for="o in operators" :key="o" :label="o" :value="o" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="阈值" prop="threshold"><el-input-number v-model="form.threshold" :precision="2" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="告警等级" prop="alarmLevel">
          <el-radio-group v-model="form.alarmLevel"><el-radio value="INFO">提示</el-radio><el-radio value="WARNING">警告</el-radio><el-radio value="CRITICAL">严重</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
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
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { listAlarmRules, createAlarmRule, updateAlarmRule, toggleAlarmRule, deleteAlarmRule } from '@/api/alarm'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const deviceTypes = ['SERVER', 'SWITCH', 'SENSOR', 'POWER', 'NETWORK']
const metricTypes = ['cpu_usage', 'memory_usage', 'disk_usage', 'temperature', 'voltage', 'packet_loss']
const operators = ['>', '>=', '<', '<=', '==', '!=']
const levelTag = (v: string) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' } as any)[v] || 'info'

const loading = ref(false)
const list = ref<any[]>([])
async function loadData() { loading.value = true; try { list.value = await listAlarmRules() } finally { loading.value = false } }

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const editing = reactive<any>({})
const form = reactive<any>({ ruleName: '', deviceType: 'SERVER', metricType: 'cpu_usage', operator: '>', threshold: 85, alarmLevel: 'WARNING', enabled: 1, description: '' })
const rules: FormRules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  metricType: [{ required: true, message: '请选择指标', trigger: 'change' }],
  operator: [{ required: true, message: '请选择运算符', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'blur' }],
  alarmLevel: [{ required: true, message: '请选择等级', trigger: 'change' }]
}
function openCreate() {
  Object.assign(editing, {})
  Object.assign(form, { ruleName: '', deviceType: 'SERVER', metricType: 'cpu_usage', operator: '>', threshold: 85, alarmLevel: 'WARNING', enabled: 1, description: '' })
  dialogVisible.value = true
}
function openEdit(row: any) {
  Object.assign(editing, row)
  Object.assign(form, { ruleName: row.ruleName, deviceType: row.deviceType, metricType: row.metricType, operator: row.operator, threshold: row.threshold, alarmLevel: row.alarmLevel, enabled: row.enabled, description: row.description })
  dialogVisible.value = true
}
async function onSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (editing.id) await updateAlarmRule(editing.id, form)
      else await createAlarmRule(form)
      ElMessage.success('保存成功')
      dialogVisible.value = false
      loadData()
    } finally { saving.value = false }
  })
}
async function toggle(row: any, v: any) {
  await toggleAlarmRule(row.id, v ? 1 : 0)
  ElMessage.success('操作成功')
  loadData()
}
async function onDelete(row: any) {
  await ElMessageBox.confirm(`确认删除规则「${row.ruleName}」?`, '提示', { type: 'warning' })
  await deleteAlarmRule(row.id)
  ElMessage.success('删除成功')
  loadData()
}
loadData()
</script>
