import request from '@/utils/request'

export function listAlarmRules() {
  return request.get('/api/alarm/rules')
}

export function createAlarmRule(data: any) {
  return request.post('/api/alarm/rules', data)
}

export function updateAlarmRule(id: number, data: any) {
  return request.put(`/api/alarm/rules/${id}`, data)
}

export function toggleAlarmRule(id: number, enabled: number) {
  return request.patch(`/api/alarm/rules/${id}/enable`, null, { params: { enabled } })
}

export function deleteAlarmRule(id: number) {
  return request.delete(`/api/alarm/rules/${id}`)
}

export function pageAlarmRecords(params: any) {
  return request.get('/api/alarm/records', { params })
}

export function getAlarmRecord(id: number) {
  return request.get(`/api/alarm/records/${id}`)
}

export function handleAlarm(id: number) {
  return request.post(`/api/alarm/records/${id}/handle`)
}

export function closeAlarm(id: number, data: { closeReason: string }) {
  return request.post(`/api/alarm/records/${id}/close`, data)
}

export function createWorkOrderFromAlarm(id: number, data: any) {
  return request.post(`/api/alarm/records/${id}/create-work-order`, data)
}
