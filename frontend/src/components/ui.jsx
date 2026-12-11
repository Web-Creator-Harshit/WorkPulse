import { Loader2, Inbox, X, ChevronLeft, ChevronRight, AlertCircle } from 'lucide-react'
export const Button = ({ variant = 'primary', loading, children, className = '', ...p }) => {
  const v = { primary: 'bg-brand-600 text-white hover:bg-brand-700', ghost: 'bg-white border border-slate-300 text-slate-700 hover:bg-slate-50', danger: 'bg-red-600 text-white hover:bg-red-700' }[variant]
  return <button {...p} disabled={p.disabled || loading} className={`inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition disabled:opacity-50 disabled:cursor-not-allowed ${v} ${className}`}>{loading && <Loader2 className="h-4 w-4 animate-spin" />}{children}</button>
}
export const Card = ({ children, className = '' }) => <div className={`rounded-xl border border-slate-200 bg-white p-5 shadow-sm ${className}`}>{children}</div>
export const Field = ({ label, error, children, hint }) => (
  <label className="block"><span className="mb-1 block text-sm font-medium text-slate-700">{label}</span>{children}
    {hint && !error && <span className="mt-1 block text-xs text-slate-500">{hint}</span>}{error && <span className="mt-1 block text-xs text-red-600">{error}</span>}</label>)
export const Spinner = () => <div className="flex justify-center py-10"><Loader2 className="h-6 w-6 animate-spin text-brand-600" /></div>
export const Skeleton = ({ rows = 5 }) => <div className="space-y-3">{Array.from({ length: rows }).map((_, i) => <div key={i} className="h-10 animate-pulse rounded-lg bg-slate-200" />)}</div>
export const Empty = ({ text = 'No data available.' }) => <div className="flex flex-col items-center gap-2 py-12 text-slate-500"><Inbox className="h-8 w-8" /><p className="text-sm">{text}</p></div>
export const ErrorBox = ({ message, onRetry }) => <div className="flex items-center gap-3 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700"><AlertCircle className="h-4 w-4 shrink-0" /><span className="flex-1">{message}</span>{onRetry && <button onClick={onRetry} className="font-medium underline">Retry</button>}</div>
export const StatusBadge = ({ status }) => {
  const m = { SUBMITTED: 'bg-green-100 text-green-700', ON_TIME: 'bg-green-100 text-green-700', LATE: 'bg-orange-100 text-orange-700', PENDING: 'bg-slate-100 text-slate-600', APPROVED: 'bg-green-100 text-green-700', REJECTED: 'bg-red-100 text-red-700', MISSING: 'bg-amber-100 text-amber-700', ACTIVE: 'bg-green-100 text-green-700', INACTIVE: 'bg-slate-200 text-slate-600', COMPLETED: 'bg-green-100 text-green-700', IN_PROGRESS: 'bg-blue-100 text-blue-700', BLOCKED: 'bg-red-100 text-red-700' }
  return <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${m[status] || 'bg-slate-100'}`}>{String(status).replace('_', ' ')}</span>
}
export const Modal = ({ title, onClose, children }) => (
  <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/40 p-0 sm:items-center sm:p-4" onClick={onClose}>
    <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-t-2xl bg-white p-6 sm:rounded-2xl" onClick={(e) => e.stopPropagation()}>
      <div className="mb-4 flex items-center justify-between"><h3 className="text-lg font-semibold">{title}</h3><button onClick={onClose}><X className="h-5 w-5" /></button></div>{children}</div></div>)
export const Pagination = ({ page, total, size, onChange }) => {
  const pages = Math.max(1, Math.ceil(total / size)); if (total <= size) return null
  return <div className="mt-4 flex items-center justify-between text-sm text-slate-600"><span>Page {page} of {pages} ({total} records)</span>
    <div className="flex gap-2"><Button variant="ghost" disabled={page <= 1} onClick={() => onChange(page - 1)}><ChevronLeft className="h-4 w-4" /></Button>
      <Button variant="ghost" disabled={page >= pages} onClick={() => onChange(page + 1)}><ChevronRight className="h-4 w-4" /></Button></div></div>
}
export const Table = ({ heads, children }) => <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="border-b border-slate-200 text-slate-500"><tr>{heads.map((h) => <th key={h} className="px-3 py-2 font-medium">{h}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">{children}</tbody></table></div>
