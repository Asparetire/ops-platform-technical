import request from '@/utils/request'

export function pageMetrics(params: any) {
  return request.get('/api/metrics', { params })
}

export function latestByDevice(deviceId: number) {
  return request.get(`/api/metrics/devices/${deviceId}/latest`)
}

export function generateMetrics() {
  return request.post('/api/metrics/generate')
}
