import { Navigate, Outlet, useLocation } from 'react-router-dom'; import { useAuth } from '../store/auth'
/** Strict gate: no/expired token => /login; wrong role => own home (admin pages are never rendered for employees, even via a hand-typed URL);
 *  pending forced password change => /profile only. The server enforces the same rules - this only avoids showing UI the caller cannot use. */
export default function ProtectedRoute({ role }) {
  const { token, user, isExpired } = useAuth(), loc = useLocation()
  if (!token || !user || isExpired()) return <Navigate to="/login" replace />
  if (user.mustChangePassword && loc.pathname !== '/profile') return <Navigate to="/profile" replace />
  if (role && user.role !== role) return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/dashboard'} replace />
  return <Outlet />
}
