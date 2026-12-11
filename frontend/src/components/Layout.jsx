import { useState } from 'react'; import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { LayoutDashboard, Users, FileText, User, LogOut, Menu, X, Activity, Settings, History, BarChart3, ShieldCheck } from 'lucide-react'; import { useAuth } from '../store/auth'
export default function Layout() {
  const { user, logout } = useAuth(), nav = useNavigate(), [open, setOpen] = useState(false), admin = user?.role === 'ADMIN'
  const links = admin ? [['/admin', 'Dashboard', LayoutDashboard], ['/admin/employees', 'Employees', Users], ['/admin/logs', 'Daily Logs', FileText], ['/admin/reports', 'Reports', BarChart3], ['/admin/audit', 'Audit', ShieldCheck], ['/admin/settings', 'Settings', Settings], ['/profile', 'Profile', User]]
    : [['/dashboard', 'My WorkLog', LayoutDashboard], ['/logs', 'History', History], ['/profile', 'Profile', User]]
  const side = (
    <div className="flex h-full flex-col bg-brand-900 p-4 text-blue-100">
      <div className="mb-8 flex items-center gap-2 px-2 text-xl font-bold text-white"><Activity className="h-6 w-6" />WorkPulse</div>
      <nav className="flex-1 space-y-1">{links.map(([to, label, Icon]) => <NavLink key={to} to={to} end onClick={() => setOpen(false)}
        className={({ isActive }) => `flex items-center gap-3 rounded-lg px-3 py-2 text-sm ${isActive ? 'bg-white/15 text-white' : 'hover:bg-white/10'}`}><Icon className="h-4 w-4" />{label}</NavLink>)}</nav>
      <button onClick={() => { logout(); nav('/login') }} className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm hover:bg-white/10"><LogOut className="h-4 w-4" />Logout</button>
    </div>)
  return (
    <div className="min-h-screen lg:flex">
      <aside className="hidden w-60 shrink-0 lg:block"><div className="fixed inset-y-0 w-60">{side}</div></aside>
      {open && <div className="fixed inset-0 z-40 lg:hidden"><div className="absolute inset-0 bg-slate-900/50" onClick={() => setOpen(false)} /><div className="absolute inset-y-0 left-0 w-64">{side}</div></div>}
      <div className="min-w-0 flex-1">
        <header className="sticky top-0 z-30 flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3">
          <button className="lg:hidden" onClick={() => setOpen(!open)}>{open ? <X /> : <Menu />}</button>
          <span className="ml-auto text-sm text-slate-600">{user?.name} · <span className="text-brand-700">{user?.role}</span></span></header>
        <main className="mx-auto max-w-6xl p-4 sm:p-6"><Outlet /></main>
      </div></div>)
}
