import request from '@/utils/request'

export function pageWorkOrders(params: any) {
  return request.get('/api/work-orders', { params })
}

export function getWorkOrder(id: number) {
  return request.get(`/api/work-orders/${id}`)
}

export function createWorkOrder(data: any) {
  return request.post('/api/work-orders', data)
}

export function assignWorkOrder(id: number, data: any) {
  return request.post(`/api/work-orders/${id}/assign`, data)
}

export function submitWorkOrderResult(id: number, data: any) {
  return request.post(`/api/work-orders/${id}/submit-result`, data)
}

export function reviewWorkOrder(id: number, data: any) {
  return request.post(`/api/work-orders/${id}/review`, data)
}

export function cancelWorkOrder(id: number, remark?: string) {
  return request.post(`/api/work-orders/${id}/cancel`, null, { params: { remark } })
}

export function getWorkOrderLogs(id: number) {
  return request.get(`/api/work-orders/${id}/logs`)
}
