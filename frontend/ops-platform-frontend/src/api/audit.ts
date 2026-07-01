import request from '@/utils/request'

export function pageAuditLogs(params: any) {
  return request.get('/api/audit-logs', { params })
}
