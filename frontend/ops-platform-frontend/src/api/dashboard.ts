import request from '@/utils/request'

export function getSummary() {
  return request.get('/api/dashboard/summary')
}

export function getAlarmTrend() {
  return request.get('/api/dashboard/alarm-trend')
}

export function getDeviceStatus() {
  return request.get('/api/dashboard/device-status')
}

export function getDeviceType() {
  return request.get('/api/dashboard/device-type')
}

export function getWorkOrderStatus() {
  return request.get('/api/dashboard/work-order-status')
}

export function getSiteAlarmRanking() {
  return request.get('/api/dashboard/site-alarm-ranking')
}
