import request from '@/utils/request'

export function login(data: { username: string; password: string }) {
  return request.post('/api/auth/login', data)
}

export function getProfile() {
  return request.get('/api/auth/profile')
}

export function logout() {
  return request.post('/api/auth/logout')
}
