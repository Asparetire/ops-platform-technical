<template>
  <div class="page-container">
    <el-card shadow="never" class="mb-16">
      <template #header>
        <div class="card-header">
          <span>知识文档</span>
          <el-upload
            v-if="authStore.hasPermission('knowledge:manage')"
            :show-file-list="false"
            :before-upload="onUpload"
            accept=".pdf,.md,.markdown,.txt"
          >
            <el-button type="primary" :icon="Upload" :loading="uploading">上传文档</el-button>
          </el-upload>
        </div>
      </template>

      <el-table :data="docs" v-loading="loadingDocs" border stripe>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="fileName" label="文件名" min-width="160" show-overflow-tooltip />
        <el-table-column prop="fileType" label="类型" width="80" align="center" />
        <el-table-column prop="chunkCount" label="切片数" width="100" align="center" />
        <el-table-column prop="fileSize" label="文件大小" width="110" align="center">
          <template #default="{ row }">{{ formatFileSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="上传时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="onDownload(row)">下载</el-button>
            <el-button
              v-if="authStore.hasPermission('knowledge:manage')"
              link
              type="danger"
              @click="onDelete(row)"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loadingDocs && docs.length === 0" description="暂无知识文档,请上传 PDF/Markdown/TXT 文档" />
    </el-card>

    <el-card shadow="never">
      <template #header>
        <span>智能问答</span>
      </template>
      <el-form @submit.prevent="onAsk">
        <el-form-item>
          <el-input
            v-model="question"
            type="textarea"
            :rows="2"
            placeholder="例如:交换机丢包率高怎么处理?"
            :disabled="asking"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Promotion" :loading="asking" @click="onAsk">提问</el-button>
          <el-button @click="question = ''; answer = ''; citations = []">清空</el-button>
          <span class="hint" v-if="providerName">LLM Provider: {{ providerName }}</span>
        </el-form-item>
      </el-form>

      <div v-if="answer" class="answer-block">
        <div class="answer-title">AI 回答</div>
        <pre class="answer-text">{{ answer }}</pre>
      </div>

      <div v-if="citations.length > 0" class="citations">
        <div class="answer-title">引用来源</div>
        <el-collapse>
          <el-collapse-item
            v-for="(c, i) in citations"
            :key="i"
            :name="i"
            :title="`[${i + 1}] ${c.docTitle} (相似度: ${formatScore(c.score)})`"
          >
            <div class="citation-text">{{ c.chunkText }}</div>
          </el-collapse-item>
        </el-collapse>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Upload, Promotion } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  uploadKnowledgeDocument,
  listKnowledgeDocuments,
  deleteKnowledgeDocument,
  downloadKnowledgeDocument,
  askKnowledge
} from '@/api/knowledge'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()

const docs = ref<any[]>([])
const loadingDocs = ref(false)
const uploading = ref(false)

const question = ref('')
const answer = ref('')
const citations = ref<any[]>([])
const asking = ref(false)
const providerName = ref('')

async function loadDocs() {
  loadingDocs.value = true
  try {
    docs.value = await listKnowledgeDocuments()
  } catch {
    docs.value = []
  } finally {
    loadingDocs.value = false
  }
}

async function onUpload(file: File) {
  if (!file) return false
  uploading.value = true
  try {
    await uploadKnowledgeDocument(file)
    ElMessage.success(`文档「${file.name}」上传成功`)
    await loadDocs()
  } catch {
    // 错误已在拦截器中提示
  } finally {
    uploading.value = false
  }
  return false
}

async function onDelete(row: any) {
  await ElMessageBox.confirm(`确认删除文档「${row.title}」?该操作会移除其全部切片。`, '提示', { type: 'warning' })
  await deleteKnowledgeDocument(row.docId)
  ElMessage.success('已删除')
  await loadDocs()
}

async function onDownload(row: any) {
  const blob = await downloadKnowledgeDocument(row.docId)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = row.fileName
  link.click()
  URL.revokeObjectURL(url)
}

async function onAsk() {
  if (!question.value.trim()) {
    ElMessage.warning('请输入问题')
    return
  }
  asking.value = true
  answer.value = ''
  citations.value = []
  providerName.value = ''
  try {
    const res: any = await askKnowledge({ question: question.value, topK: 5 })
    answer.value = res.answer || '(无回答)'
    citations.value = res.citations || []
    providerName.value = res.provider || 'fallback (未配置 LLM)'
  } finally {
    asking.value = false
  }
}

function formatScore(s: number | undefined) {
  if (s === undefined || s === null) return '-'
  return (s * 100).toFixed(1) + '%'
}

function formatFileSize(size: number | undefined) {
  if (!size) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

loadDocs()
</script>

<style scoped>
.mb-16 { margin-bottom: 16px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.hint { margin-left: 12px; color: #888; font-size: 12px; }
.answer-block { margin-top: 16px; padding: 12px 16px; background: #f6f8fa; border-radius: 4px; }
.answer-title { font-weight: 600; margin-bottom: 8px; }
.answer-text { white-space: pre-wrap; word-wrap: break-word; margin: 0; font-family: inherit; line-height: 1.6; }
.citations { margin-top: 16px; }
.citation-text { white-space: pre-wrap; color: #555; line-height: 1.6; padding: 4px 0; }
</style>
