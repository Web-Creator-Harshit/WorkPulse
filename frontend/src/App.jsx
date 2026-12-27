import { useEffect } from 'react'; import { Navigate, Route, Routes } from 'react-router-dom'; import { useAuth } from './store/auth'
import Layout from './components/Layout'; import ProtectedRoute from './components/ProtectedRoute'
import Login from './pages/Login'; import AdminDashboard from './pages/AdminDashboard'; import EmployeeDashboard from './pages/EmployeeDashboard'; import MyLogs from './pages/MyLogs'
import LogForm from './pages/LogForm'; import LogDetail from './pages/LogDetail'; import Employees from './pages/Employees'; import AllLogs from './pages/AllLogs'; import Profile from './pages/Profile'; import Settings from './pages/Settings'; import Reports from './pages/Reports'; import Audit from './pages/Audit'
import SignupRequests from './pages/SignupRequests'; import Analytics from './pages/Analytics'; import Notifications from './pages/Notifications'; import EmployeePerformance from './pages/EmployeePerformance'
export default function App() {
  const { token, user, isExpired, logout } = useAuth()
  useEffect(() => { const t = setInterval(() => { if (useAuth.getState().isExpired()) logout() }, 30000); return () => clearInterval(t) }, [logout])   // auto sign-out when the JWT expires
  const valid = !!token && !!user && !isExpired()
  return (
    <Routes>
      <Route path="/login" element={valid ? <Navigate to={user.role === 'ADMIN' ? '/admin' : '/dashboard'} replace /> : <Login />} />
      <Route element={<ProtectedRoute />}><Route element={<Layout />}>
        <Route path="/profile" element={<Profile />} /><Route path="/logs/:id" element={<LogDetail />} />
        <Route element={<ProtectedRoute role="EMPLOYEE" />}><Route path="/dashboard" element={<EmployeeDashboard />} /><Route path="/logs" element={<MyLogs />} /><Route path="/logs/new" element={<LogForm />} /><Route path="/logs/:id/edit" element={<LogForm />} /></Route>
        <Route element={<ProtectedRoute role="ADMIN" />}><Route path="/admin" element={<AdminDashboard />} /><Route path="/admin/employees" element={<Employees />} /><Route path="/admin/logs" element={<AllLogs />} /><Route path="/admin/logs/:id/edit" element={<LogForm />} /><Route path="/admin/settings" element={<Settings />} /><Route path="/admin/reports" element={<Reports />} /><Route path="/admin/audit" element={<Audit />} /><Route path="/admin/signups" element={<SignupRequests />} /><Route path="/admin/analytics" element={<Analytics />} /><Route path="/admin/notifications" element={<Notifications />} /><Route path="/admin/employees/:id/performance" element={<EmployeePerformance />} /></Route>
      </Route></Route>
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>)
}
