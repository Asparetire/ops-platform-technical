<template>
  <div class="page-container" v-loading="loading">
    <el-page-header title="返回" @back="$router.back()">
      <template #content><span class="page-header-title">工单详情 - {{ wo.orderNo }}</span></template>
    </el-page-header>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>工单信息</template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="工单编号">{{ wo.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="标题">{{ wo.title }}</el-descriptions-item>
            <el-descriptions-item label="设备">{{ wo.deviceName }} ({{ wo.deviceCode }})</el-descriptions-item>
            <el-descriptions-item label="关联告警">{{ wo.alarmNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="优先级"><el-tag :type="priorityTag(wo.priority)">{{ priorityLabel(wo.priority) }}</el-tag></el-descriptions-item>
            <el-descriptions-item label="状态"><el-tag :type="statusTag(wo.status)">{{ statusLabel(wo.status) }}</el-tag></el-descriptions-item>
            <el-descriptions-item label="创建人">{{ wo.creatorName }}</el-descriptions-item>
            <el-descriptions-item label="处理人">{{ wo.assigneeName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="审核人">{{ wo.reviewUserName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDateTime(wo.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ formatDateTime(wo.finishedAt) }}</el-descriptions-item>
            <el-descriptions-item label="描述" :span="2">{{ wo.description || '-' }}</el-descriptions-item>
            <el-descriptions-item label="处理结果" :span="2">{{ wo.processResult || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>操作</template>
          <el-space direction="vertical" fill style="width: 100%">
            <el-button type="primary" style="width: 100%" @click="assignVisible = true" :disabled="wo.status !== 'PENDING_ASSIGN'" v-if="authStore.hasPermission('workorder:assign')">派单</el-button>
            <el-button type="primary" style="width: 100%" @click="openSubmit" :disabled="wo.status !== 'PROCESSING'" v-if="authStore.hasPermission('workorder:process')">提交处理结果</el-button>
            <el-button type="success" style="width: 100%" @click="openReview" :disabled="wo.status !== 'PENDING_REVIEW'" v-if="authStore.hasPermission('workorder:audit')">审核</el-button>
            <el-button type="danger" style="width: 100%" @click="onCancel" :disabled="!['PENDING_ASSIGN','PROCESSING'].includes(wo.status)" v-if="authStore.hasPermission('workorder:assign')">取消工单</el-button>
            <el-button style="width: 100%" @click="refresh">刷新</el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>流转时间线</template>
      <el-timeline>
        <el-timeline-item v-for="log in logs" :key="log.id" :timestamp="formatDateTime(log.createdAt)" placement="top" :type="timelineType(log.toStatus)">
          <div class="timeline-title">{{ log.operation }} <el-tag size="small" :type="statusTag(log.toStatus)">{{ statusLabel(log.toStatus) }}</el-tag></div>
          <div class="timeline-meta">操作人:{{ log.operatorName || '-' }} <span v-if="log.remark"> | 备注:{{ log.remark }}</span></div>
          <div class="timeline-meta" v-if="log.fromStatus">从 {{ statusLabel(log.fromStatus) }} 流转到 {{ statusLabel(log.toStatus) }}</div>
        </el-timeline-item>
      </el-timeline>
    </el-card>

    <el-dialog v-model="assignVisible" title="派单" width="420px">
      <el-form label-width="80px">
        <el-form-item label="处理人">
          <el-select v-model="assignForm.assigneeId" filterable placeholder="选择处理人" style="width: 100%">
            <el-option v-for="u in engineers" :key="u.id" :label="u.realName || u.username" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="assignForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="onAssign">派单</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="submitVisible" title="提交处理结果" width="480px">
      <el-form label-width="80px">
        <el-form-item label="处理结果" required><el-input v-model="submitForm.processResult" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="onSubmit">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewVisible" title="审核" width="440px">
      <el-form label-width="80px">
        <el-form-item label="审核结果">
          <el-radio-group v-model="reviewForm.approved"><el-radio :value="true">通过</el-radio><el-radio :value="false">驳回</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="reviewForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="onReview">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getWorkOrder, getWorkOrderLogs, assignWorkOrder, submitWorkOrderResult, reviewWorkOrder, cancelWorkOrder } from '@/api/workOrder'
import { pageUsers } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const authStore = useAuthStore()
const loading = ref(false)
const wo = ref<any>({})
const logs = ref<any[]>([])
const engineers = ref<any[]>([])

const statusLabel = (v: string) => ({ PENDING_ASSIGN: '待派单', PROCESSING: '处理中', PENDING_REVIEW: '待审核', CLOSED: '已关闭', CANCELLED: '已取消' } as any)[v] || v
const statusTag = (v: string) => ({ PENDING_ASSIGN: 'warning', PROCESSING: '', PENDING_REVIEW: 'warning', CLOSED: 'success', CANCELLED: 'info' } as any)[v] || 'info'
const priorityLabel = (v: string) => ({ LOW: '低', MEDIUM: '中', HIGH: '高', URGENT: '紧急' } as any)[v] || v
const priorityTag = (v: string) => ({ LOW: 'info', MEDIUM: '', HIGH: 'warning', URGENT: 'danger' } as any)[v] || 'info'
const timelineType = (v: string) => ({ CLOSED: 'success', CANCELLED: 'info', PROCESSING: 'primary', PENDING_REVIEW: 'warning' } as any)[v] || 'primary'

async function load() {
  const id = Number(route.params.id)
  loading.value = true
  try {
    wo.value = await getWorkOrder(id)
    logs.value = await getWorkOrderLogs(id)
  } finally { loading.value = false }
}
async function refresh() { await load() }

const assignVisible = ref(false)
const assignForm = reactive({ assigneeId: undefined as number | undefined, remark: '' })
const acting = ref(false)
async function onAssign() {
  if (!assignForm.assigneeId) { ElMessage.warning('请选择处理人'); return }
  acting.value = true
  try { await assignWorkOrder(wo.value.id, assignForm); ElMessage.success('派单成功'); assignVisible.value = false; load() }
  finally { acting.value = false }
}

const submitVisible = ref(false)
const submitForm = reactive({ processResult: '' })
function openSubmit() { submitForm.processResult = wo.value.processResult || ''; submitVisible.value = true }
async function onSubmit() {
  if (!submitForm.processResult) { ElMessage.warning('请填写处理结果'); return }
  acting.value = true
  try { await submitWorkOrderResult(wo.value.id, submitForm); ElMessage.success('已提交,等待审核'); submitVisible.value = false; load() }
  finally { acting.value = false }
}

const reviewVisible = ref(false)
const reviewForm = reactive({ approved: true, remark: '' })
function openReview() { reviewForm.approved = true; reviewForm.remark = ''; reviewVisible.value = true }
async function onReview() {
  acting.value = true
  try { await reviewWorkOrder(wo.value.id, reviewForm); ElMessage.success(reviewForm.approved ? '审核通过' : '已驳回'); reviewVisible.value = false; load() }
  finally { acting.value = false }
}

async function onCancel() {
  const { value } = await ElMessageBox.prompt('请输入取消原因', '取消工单', { inputType: 'textarea', inputPlaceholder: '取消原因(选填)' }).catch(() => ({ value: '' }))
  await cancelWorkOrder(wo.value.id, value)
  ElMessage.success('工单已取消')
  load()
}

onMounted(async () => {
  load()
  const res: any = await pageUsers({ page: 1, size: 100, roleCode: 'ENGINEER' })
  engineers.value = res.records
})
</script>

<style scoped>
.page-header-title { font-size: 16px; font-weight: 600; }
.timeline-title { font-weight: 600; margin-bottom: 4px; }
.timeline-meta { font-size: 12px; color: #909399; }
</style>
