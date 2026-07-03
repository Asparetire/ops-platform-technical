<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" class="search-bar" @submit.prevent="onSearch">
        <el-form-item label="设备">
          <el-select v-model="query.deviceId" placeholder="全部" clearable filterable style="width: 200px">
            <el-option v-for="d in devices" :key="d.id" :label="d.deviceName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="等级">
          <el-select v-model="query.alarmLevel" placeholder="全部" clearable style="width: 120px">
            <el-option label="提示" value="INFO" /><el-option label="警告" value="WARNING" /><el-option label="严重" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="未处理" value="UNHANDLED" /><el-option label="处理中" value="PROCESSING" /><el-option label="已关闭" value="CLOSED" />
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
        <el-table-column prop="alarmNo" label="告警编号" width="170" />
        <el-table-column prop="deviceName" label="设备" min-width="120" />
        <el-table-column prop="alarmLevel" label="等级" width="80" align="center">
          <template #default="{ row }"><el-tag :type="levelTag(row.alarmLevel)">{{ row.alarmLevel }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="metricType" label="指标" width="110" />
        <el-table-column prop="metricValue" label="值" width="90" align="right" />
        <el-table-column prop="alarmContent" label="内容" min-width="260" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发生时间" width="160"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button link type="warning" @click="onHandle(row)" v-if="row.status === 'UNHANDLED' && authStore.hasPermission('alarm:record:handle')">处理</el-button>
            <el-button link type="success" @click="openClose(row)" v-if="row.status !== 'CLOSED' && authStore.hasPermission('alarm:record:handle')">关闭</el-button>
            <el-button link type="primary" @click="openCreateWorkOrder(row)" v-if="row.status !== 'CLOSED' && authStore.hasPermission('workorder:create')">创建工单</el-button>
            <el-button link type="info" @click="openAiSuggestion(row)" v-if="authStore.hasPermission('alarm:record:list')">AI 建议</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="closeVisible" title="关闭告警" width="480px">
      <el-form label-width="80px">
        <el-form-item label="告警">{{ current.alarmNo }}</el-form-item>
        <el-form-item label="关闭原因" required>
          <el-input v-model="closeForm.closeReason" type="textarea" :rows="3" placeholder="请填写关闭原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="closeVisible = false">取消</el-button>
        <el-button type="primary" :loading="closing" @click="onClose">确认关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="woVisible" title="从告警创建工单" width="520px">
      <el-form ref="woFormRef" :model="woForm" :rules="woRules" label-width="80px">
        <el-form-item label="告警">{{ current.alarmNo }}</el-form-item>
        <el-form-item label="标题" prop="title"><el-input v-model="woForm.title" /></el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="woForm.priority" style="width: 100%">
            <el-option label="低" value="LOW" /><el-option label="中" value="MEDIUM" /><el-option label="高" value="HIGH" /><el-option label="紧急" value="URGENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述"><el-input v-model="woForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="woVisible = false">取消</el-button>
        <el-button type="primary" :loading="creatingWo" @click="onCreateWorkOrder">创建</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="aiVisible" title="AI 故障处理建议" size="640px" :close-on-click-modal="false">
      <div v-loading="aiLoading" class="ai-drawer">
        <el-alert type="info" :closable="false" show-icon>
          <template #title>
            <span style="font-weight: 600;">告警上下文</span>
          </template>
          <div class="ai-context">
            <div>编号: {{ current.alarmNo }}</div>
            <div>设备: {{ current.deviceName }} ({{ current.deviceCode }})</div>
            <div>指标: {{ current.metricType }} = {{ current.metricValue }}</div>
            <div>等级: {{ current.alarmLevel }}</div>
            <div>内容: {{ current.alarmContent }}</div>
          </div>
        </el-alert>

        <div v-if="aiAnswer" class="ai-answer-block">
          <div class="ai-section-title">AI 处理建议<span v-if="aiProvider" class="ai-provider">({{ aiProvider }})</span></div>
          <pre class="ai-answer-text">{{ aiAnswer }}</pre>
        </div>

        <div v-if="aiCitations.length > 0" class="ai-answer-block">
          <div class="ai-section-title">引用来源</div>
          <el-collapse>
            <el-collapse-item
              v-for="(c, i) in aiCitations"
              :key="i"
              :name="i"
              :title="`[${i + 1}] ${c.docTitle} (相似度: ${formatScore(c.score)})`"
            >
              <div class="ai-citation-text">{{ c.chunkText }}</div>
            </el-collapse-item>
          </el-collapse>
        </div>

        <el-empty v-if="!aiLoading && !aiAnswer && !aiCitations.length" description="点击下方按钮获取 AI 处理建议" />
      </div>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="aiVisible = false">关闭</el-button>
          <el-button type="primary" :loading="aiLoading" @click="loadAiSuggestion">重新生成</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { pageAlarmRecords, handleAlarm, closeAlarm, createWorkOrderFromAlarm } from '@/api/alarm'
import { getAlarmAiSuggestion } from '@/api/knowledge'
import { listAllDevices } from '@/api/device'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const router = useRouter()
const levelTag = (v: string) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' } as any)[v] || 'info'
const statusTag = (v: string) => ({ UNHANDLED: 'danger', PROCESSING: 'warning', CLOSED: 'success' } as any)[v] || 'info'
const statusLabel = (v: string) => ({ UNHANDLED: '未处理', PROCESSING: '处理中', CLOSED: '已关闭' } as any)[v] || v

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const devices = ref<any[]>([])
const timeRange = ref<string[] | null>(null)
const query = reactive({ page: 1, size: 10, deviceId: undefined as number | undefined, alarmLevel: '', status: '', startTime: '', endTime: '' })

async function loadData() {
  if (timeRange.value && timeRange.value.length === 2) { query.startTime = timeRange.value[0]; query.endTime = timeRange.value[1] }
  else { query.startTime = ''; query.endTime = '' }
  loading.value = true
  try {
    const res: any = await pageAlarmRecords(query)
    list.value = res.records; total.value = res.total
  } finally { loading.value = false }
}
async function loadDevices() { devices.value = await listAllDevices() }
function onSearch() { query.page = 1; loadData() }
function onReset() { query.deviceId = undefined; query.alarmLevel = ''; query.status = ''; timeRange.value = null; onSearch() }

async function onHandle(row: any) {
  await ElMessageBox.confirm(`确认将告警「${row.alarmNo}」标记为处理中?`, '提示', { type: 'warning' })
  await handleAlarm(row.id)
  ElMessage.success('已标记处理中')
  loadData()
}

const closeVisible = ref(false)
const closing = ref(false)
const current = reactive<any>({})
const closeForm = reactive({ closeReason: '' })
function openClose(row: any) { Object.assign(current, row); closeForm.closeReason = ''; closeVisible.value = true }
async function onClose() {
  if (!closeForm.closeReason) { ElMessage.warning('请填写关闭原因'); return }
  closing.value = true
  try {
    await closeAlarm(current.id, { closeReason: closeForm.closeReason })
    ElMessage.success('告警已关闭')
    closeVisible.value = false
    loadData()
  } finally { closing.value = false }
}

const woVisible = ref(false)
const creatingWo = ref(false)
const woFormRef = ref<FormInstance>()
const woForm = reactive({ title: '', priority: 'MEDIUM', description: '' })
const woRules: FormRules = { title: [{ required: true, message: '请输入标题', trigger: 'blur' }] }
function openCreateWorkOrder(row: any) {
  Object.assign(current, row)
  woForm.title = `处理 ${row.deviceName || ''} 告警`
  woForm.priority = row.alarmLevel === 'CRITICAL' ? 'URGENT' : (row.alarmLevel === 'WARNING' ? 'HIGH' : 'MEDIUM')
  woForm.description = row.alarmContent
  woVisible.value = true
}
async function onCreateWorkOrder() {
  if (!woFormRef.value) return
  await woFormRef.value.validate(async (valid) => {
    if (!valid) return
    creatingWo.value = true
    try {
      const id: any = await createWorkOrderFromAlarm(current.id, woForm)
      ElMessage.success('工单已创建')
      woVisible.value = false
      router.push(`/work-orders/${id}`)
    } finally { creatingWo.value = false }
  })
}

const aiVisible = ref(false)
const aiLoading = ref(false)
const aiAnswer = ref('')
const aiCitations = ref<any[]>([])
const aiProvider = ref('')

function openAiSuggestion(row: any) {
  Object.assign(current, row)
  aiAnswer.value = ''
  aiCitations.value = []
  aiProvider.value = ''
  aiVisible.value = true
  loadAiSuggestion()
}

async function loadAiSuggestion() {
  if (!current.id) return
  aiLoading.value = true
  aiAnswer.value = ''
  aiCitations.value = []
  aiProvider.value = ''
  try {
    const res: any = await getAlarmAiSuggestion(current.id)
    aiAnswer.value = res.answer || '(无回答)'
    aiCitations.value = res.citations || []
    aiProvider.value = res.provider || ''
  } finally {
    aiLoading.value = false
  }
}

function formatScore(s: number | undefined) {
  if (s === undefined || s === null) return '-'
  return (s * 100).toFixed(1) + '%'
}

loadDevices()
loadData()
</script>

<style scoped>
.ai-drawer { padding: 0 4px; }
.ai-context { margin-top: 4px; font-size: 13px; line-height: 1.8; }
.ai-answer-block { margin-top: 16px; padding: 12px 16px; background: #f6f8fa; border-radius: 4px; }
.ai-section-title { font-weight: 600; margin-bottom: 8px; }
.ai-provider { margin-left: 8px; font-size: 12px; color: #888; font-weight: normal; }
.ai-answer-text { white-space: pre-wrap; word-wrap: break-word; margin: 0; font-family: inherit; line-height: 1.6; }
.ai-citation-text { white-space: pre-wrap; color: #555; line-height: 1.6; padding: 4px 0; }
</style>
