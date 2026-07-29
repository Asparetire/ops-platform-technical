import request from '@/utils/request'

export function uploadKnowledgeDocument(file: File, onProgress?: (pct: number) => void) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/knowledge/documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e: any) => {
      if (onProgress && e.total) onProgress(Math.round((e.loaded / e.total) * 100))
    }
  })
}

export function listKnowledgeDocuments() {
  return request.get('/api/knowledge/documents')
}

export function deleteKnowledgeDocument(docId: string) {
  return request.delete(`/api/knowledge/documents/${docId}`)
}

export function downloadKnowledgeDocument(docId: string) {
  return request.get<Blob>(`/api/knowledge/documents/${docId}/download`, {
    responseType: 'blob'
  })
}

export function askKnowledge(data: { question: string; context?: string; topK?: number }) {
  return request.post('/api/knowledge/ask', data)
}

export function getAlarmAiSuggestion(id: number) {
  return request.get(`/api/alarm/records/${id}/ai-suggestion`)
}
