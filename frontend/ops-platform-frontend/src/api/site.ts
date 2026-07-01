import request from '@/utils/request'

export function pageSites(params: any) {
  return request.get('/api/sites', { params })
}

export function listAllSites() {
  return request.get('/api/sites/all')
}

export function getSite(id: number) {
  return request.get(`/api/sites/${id}`)
}

export function createSite(data: any) {
  return request.post('/api/sites', data)
}

export function updateSite(id: number, data: any) {
  return request.put(`/api/sites/${id}`, data)
}

export function deleteSite(id: number) {
  return request.delete(`/api/sites/${id}`)
}

export function toggleSiteStatus(id: number, status: string) {
  return request.patch(`/api/sites/${id}/status`, null, { params: { status } })
}
