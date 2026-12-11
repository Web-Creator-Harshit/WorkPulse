import axios from 'axios'; import { useAuth } from '../store/auth'
const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8000/api' })
api.interceptors.request.use((c) => { const t = useAuth.getState().token; if (t) c.headers.Authorization = `Bearer ${t}`; return c })
api.interceptors.response.use((r) => r, (e) => {
  if (e.response?.status === 401 && !e.config.url.includes('/auth/login')) { useAuth.getState().logout(); window.location.href = '/login' }
  return Promise.reject(e)
})
export const errMsg = (e) => e.response?.data?.errors?.[0] || e.response?.data?.message || (e.request ? 'Unable to connect to the server. Please check your internet connection and make sure the backend service is running.' : 'Something went wrong. Please try again.')
const d = (r) => r.data
const pg = (r) => ({ items: r.data.items, total: r.data.total }) // backend: {items,total,page,size,totalPages}; page is 1-based
// Employee identity always comes from the JWT — no userId is ever sent.
export const authApi = {
  login: (b) => api.post('/auth/login', b).then(d),
  register: (b) => api.post('/auth/register', b).then(d),
  changePassword: (b) => api.put('/employee/password', b),
}
export const logsApi = {
  today: () => api.get('/employee/logs/today').then(d).catch((e) => (e.response?.status === 404 ? null : Promise.reject(e))),
  mine: (p) => api.get('/employee/logs', { params: p }).then(pg),
  get: (id) => api.get(`/employee/logs/${id}`).then(d),
  create: (b) => api.post('/employee/logs', b).then(d),
  update: (id, b) => api.put(`/employee/logs/${id}`, b).then(d),
}
export const deptApi = { list: () => api.get('/departments').then(d) }
export const adminApi = {
  dashboard: () => api.get('/admin/dashboard').then(d),
  logs: (p) => api.get('/admin/logs', { params: p }).then(pg),
  missing: (date) => api.get('/admin/logs/missing', { params: { date } }).then(d),
  log: (id) => api.get(`/admin/logs/${id}`).then(d),
  updateLog: (id, b) => api.put(`/admin/logs/${id}`, b).then(d),
  deleteLog: (id) => api.delete(`/admin/logs/${id}`),
  employees: (p) => api.get('/admin/employees', { params: p }).then(pg),
  createEmployee: (b) => api.post('/admin/employees', b).then(d),
  updateEmployee: (id, b) => api.put(`/admin/employees/${id}`, b).then(d),
  setStatus: (id, active) => api.put(`/admin/employees/${id}/${active ? 'activate' : 'deactivate'}`),
  resetPassword: (id) => api.put(`/admin/employees/${id}/reset-password`).then(d),
  approve: (id) => api.put(`/admin/logs/${id}/approve`).then(d),
  reject: (id, reason) => api.put(`/admin/logs/${id}/reject`, { reason }).then(d),
  report: (p) => api.get('/admin/reports/summary', { params: p }).then(d),
  exportReport: (p, format) => api.get('/admin/reports/export', { params: { ...p, format }, responseType: 'blob' }).then(d),
  audit: (p) => api.get('/admin/audit', { params: p }).then(pg),
  settings: () => api.get('/admin/settings').then(d),
  saveSettings: (b) => api.put('/admin/settings', b).then(d),
}
