import request from '@/utils/request'

export function pageUsers(params: any) {
  return request.get('/api/users', { params })
}

export function getUser(id: number) {
  return request.get(`/api/users/${id}`)
}

export function createUser(data: any) {
  return request.post('/api/users', data)
}

export function updateUser(id: number, data: any) {
  return request.put(`/api/users/${id}`, data)
}

export function deleteUser(id: number) {
  return request.delete(`/api/users/${id}`)
}

export function toggleUserStatus(id: number, status: number) {
  return request.patch(`/api/users/${id}/status`, null, { params: { status } })
}

export function resetPassword(id: number, newPassword?: string) {
  return request.patch(`/api/users/${id}/password`, null, { params: { newPassword } })
}

export function listRoles() {
  return request.get('/api/roles')
}
