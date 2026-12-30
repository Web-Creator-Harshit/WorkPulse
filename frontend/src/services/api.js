import axios from 'axios'; import { useAuth } from '../store/auth'
export const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8000/api'
const api = axios.create({ baseURL: API_BASE, timeout: 30000 })
const apiOrigin = () => { try { return new URL(API_BASE).origin } catch { return API_BASE } }
/** Is anything answering at the backend address? `no-cors` makes this succeed even if CORS would block the real call, so it tells "server down" apart from "origin not allowed". */
export const pingBackend = async () => {
  const c = new AbortController(), t = setTimeout(() => c.abort(), 30000)
  try { await fetch(`${apiOrigin()}/actuator/health`, { mode: 'no-cors', cache: 'no-store', signal: c.signal }); return true } catch { return false } finally { clearTimeout(t) } }
api.interceptors.request.use((c) => {
  const s = useAuth.getState()
  if (s.token && s.isExpired()) { s.logout(); window.location.assign('/login?expired=1'); return Promise.reject(new axios.CanceledError('Session expired')) }
  if (s.token) c.headers.Authorization = `Bearer ${s.token}`   // the token only ever travels in this header - never in a URL
  return c
})
api.interceptors.response.use((r) => r, (e) => {
  const st = e.response?.status, code = e.response?.data?.errors?.[0], s = useAuth.getState()
  if (st === 401 && !e.config?.url?.includes('/auth/login')) { s.logout(); window.location.assign('/login?expired=1') }
  if (st === 403 && code === 'PASSWORD_CHANGE_REQUIRED') { if (s.user) s.setUser({ ...s.user, mustChangePassword: true }); if (!window.location.pathname.startsWith('/profile')) window.location.assign('/profile') }
  return Promise.reject(e)
})
export const errMsg = (e) => {
  if (e?.code === 'ERR_CANCELED') return 'Your session has expired. Please sign in again.'
  if (e?.response?.status === 429) return e.response.data?.message || 'Too many requests. Please wait a moment and try again.'
  return e?.response?.data?.errors?.[0] || e?.response?.data?.message || (e?.request ? `Unable to reach the server at ${apiOrigin()}. Make sure the backend is running, and open this app at http://localhost:5173.` : 'Something went wrong. Please try again.') }
const d = (r) => r.data
const pg = (r) => ({ items: r.data.items, total: r.data.total }) // backend: {items,total,page,size,totalPages}; page is 1-based
// Identity always comes from the JWT on the server - no user id is ever sent for employee-scoped calls.
export const authApi = {
  login: (b) => api.post('/auth/login', b).then(d),
  signup: (b) => api.post('/auth/signup', b).then(d),   // files a request only: no account exists until an admin approves it
  logout: () => api.post('/auth/logout').catch(() => {}),   // revokes the token server-side; the client clears its copy regardless
  changePassword: (b) => api.put('/employee/password', b).then(d),   // returns { token, user }: the old token is revoked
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
  exportReport: (p, format) => api.get('/admin/reports/export', { params: { ...p, format }, responseType: 'blob' }).then(d),   // Authorization header only
  audit: (p) => api.get('/admin/audit', { params: p }).then(pg),
  settings: () => api.get('/admin/settings').then(d),
  saveSettings: (b) => api.put('/admin/settings', b).then(d),
  analytics: (days) => api.get('/admin/analytics', { params: { days } }).then(d),
  performance: (id) => api.get(`/admin/employees/${id}/performance`).then(d),
  notifications: () => api.get('/admin/notifications').then(d),
  signups: (p) => api.get('/admin/signup-requests', { params: p }).then(pg),
  approveSignup: (id, departmentId) => api.put(`/admin/signup-requests/${id}/approve`, { departmentId: departmentId || null }).then(d),
  rejectSignup: (id, reason) => api.put(`/admin/signup-requests/${id}/reject`, { reason }).then(d),
}
