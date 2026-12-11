import { Navigate, Outlet } from 'react-router-dom'; import { useAuth } from '../store/auth'
export default function ProtectedRoute({ role }) {
  const { token, user } = useAuth()
  if (!token) return <Navigate to="/login" replace />
  if (role && user?.role !== role) return <Navigate to={user?.role === 'ADMIN' ? '/admin' : '/dashboard'} replace />
  return <Outlet />
}
