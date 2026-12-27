import { useEffect } from 'react'; import { Link } from 'react-router-dom'; import { AlertTriangle, Info, ShieldAlert, RefreshCw } from 'lucide-react'
import { adminApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate } from '../utils/format'; import { markSeen } from '../utils/notifications'; import { Button, Card, Skeleton, Empty, ErrorBox } from '../components/ui'
const SEV = { HIGH: [ShieldAlert, 'text-red-600 bg-red-50'], WARNING: [AlertTriangle, 'text-amber-600 bg-amber-50'], INFO: [Info, 'text-brand-600 bg-brand-50'] }
export default function Notifications() {
  const { data, loading, error, reload } = useFetch(adminApi.notifications)
  useEffect(() => { if (data?.length) markSeen(data.map((n) => n.id)) }, [data])   // opening the centre marks everything as read
  return (
    <div className="mx-auto max-w-3xl space-y-4"><div className="flex items-center justify-between"><h1 className="text-2xl font-bold">Notifications</h1><Button variant="ghost" onClick={reload}><RefreshCw className="h-4 w-4" />Refresh</Button></div>
      {error && <ErrorBox message={error} onRetry={reload} />}
      <Card>{loading ? <Skeleton rows={4} /> : !data?.length ? <Empty text="You're all caught up. No alerts right now." /> :
        <ul className="divide-y divide-slate-100">{data.map((n) => { const [Icon, c] = SEV[n.severity] || SEV.INFO
          return (<li key={n.id} className="flex items-start gap-3 py-3"><span className={`mt-0.5 rounded-lg p-2 ${c}`}><Icon className="h-4 w-4" /></span>
            <div className="min-w-0 flex-1"><div className="font-medium">{n.title}</div><p className="text-sm text-slate-600">{n.message}</p><div className="mt-1 text-xs text-slate-400">{fmtDate(n.createdAt, 'dd MMM yyyy, hh:mm a')}</div></div>
            {n.link && <Link className="shrink-0 text-sm text-brand-600 hover:underline" to={n.link}>View</Link>}</li>) })}</ul>}</Card></div>)
}
