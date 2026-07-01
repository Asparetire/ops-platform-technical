import request from '@/utils/request'

export function pageDevices(params: any) {
  return request.get('/api/devices', { params })
}

export function listAllDevices() {
  return request.get('/api/devices/all')
}

export function getDevice(id: number) {
  return request.get(`/api/devices/${id}`)
}

export function createDevice(data: any) {
  return request.post('/api/devices', data)
}

export function updateDevice(id: number, data: any) {
  return request.put(`/api/devices/${id}`, data)
}

export function deleteDevice(id: number) {
  return request.delete(`/api/devices/${id}`)
}
