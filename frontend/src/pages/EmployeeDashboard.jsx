import { Link } from 'react-router-dom'; import { CheckCircle2, PenLine } from 'lucide-react'
import { logsApi } from '../services/api'; import { useAuth } from '../store/auth'; import { useFetch } from '../hooks/useFetch'; import { fmtDate } from '../utils/format'
import { Card, Skeleton, ErrorBox, Empty, StatusBadge } from '../components/ui'
export default function EmployeeDashboard() {
  const user = useAuth((s) => s.user), today = useFetch(logsApi.today), recent = useFetch(() => logsApi.mine({ page: 1, size: 10 }))
  const h = new Date().getHours(), greet = h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening', log = today.data
  return (
    <div className="space-y-6"><h1 className="text-2xl font-bold">{greet}, {user?.name?.split(' ')[0]}</h1>
      {today.error && <ErrorBox message={today.error} onRetry={today.reload} />}
      <Card className={log ? 'border-green-200 bg-green-50' : 'border-brand-100 bg-brand-50'}>
        {today.loading ? <Skeleton rows={2} /> : <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
          <div className="flex items-center gap-4">{log ? <CheckCircle2 className="h-10 w-10 text-green-600" /> : <PenLine className="h-10 w-10 text-brand-600" />}
            <div><div className="flex items-center gap-2 text-lg font-semibold">{log ? `Submitted at ${fmtDate(log.submittedAt, 'hh:mm a')}` : 'Today\'s log has not been submitted yet'}{log && <StatusBadge status={log.status} />}</div>
              <div className="text-sm text-slate-600">{log ? `${log.totalHours} hours logged` : 'Takes under 2 minutes.'}</div></div></div>
          {log ? <div className="flex flex-wrap items-center gap-2"><Link to={`/logs/${log.id}`} className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium">View</Link>
            {log.editable ? <Link to={`/logs/${log.id}/edit`} className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white">Edit</Link> : <span className="text-xs text-slate-500">Deadline has passed — read-only</span>}</div>
            : <Link to="/logs/new" className="rounded-lg bg-brand-600 px-5 py-2.5 text-sm font-medium text-white hover:bg-brand-700">Submit Today's Work Log</Link>}</div>}
      </Card>
      <Card><div className="mb-3 flex items-center justify-between"><h2 className="font-semibold">Recent logs</h2><Link to="/logs" className="text-sm text-brand-600 hover:underline">Full history</Link></div>
        {recent.loading ? <Skeleton rows={4} /> : recent.error ? <ErrorBox message={recent.error} onRetry={recent.reload} /> : !recent.data?.items?.length ? <Empty text="No logs yet. Submit your first log!" /> :
          <ul className="divide-y divide-slate-100">{recent.data.items.map((l) => (
            <li key={l.id}><Link to={`/logs/${l.id}`} className="flex items-center justify-between gap-3 py-3 hover:bg-slate-50">
              <div className="min-w-0"><div className="text-sm font-medium">{fmtDate(l.date, 'EEE, dd MMM yyyy')}</div><div className="truncate text-sm text-slate-500">{l.workSummary}</div></div>
              <div className="flex shrink-0 items-center gap-3"><StatusBadge status={l.status} /><span className="text-sm text-slate-600">{l.totalHours}h</span></div></Link></li>))}</ul>}
      </Card></div>)
}
