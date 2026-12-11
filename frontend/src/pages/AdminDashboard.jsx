import { Users, CheckCircle2, AlertTriangle, Clock } from 'lucide-react'; import { Link } from 'react-router-dom'
import { adminApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { Card, Skeleton, ErrorBox, Table, StatusBadge, Empty } from '../components/ui'
export default function AdminDashboard() {
  const { data, loading, error, reload } = useFetch(adminApi.dashboard)
  const cards = data && [['Total Active Employees', data.totalEmployees, Users, 'text-brand-600 bg-brand-50'], ["Today's Submitted", data.submittedToday, CheckCircle2, 'text-green-600 bg-green-50'],
    ["Today's Missing", data.missingToday, AlertTriangle, 'text-amber-600 bg-amber-50'], ['Total Hours', data.totalHours, Clock, 'text-indigo-600 bg-indigo-50']]
  return (
    <div className="space-y-6"><h1 className="text-2xl font-bold">Admin Dashboard</h1>
      {error && <ErrorBox message={error} onRetry={reload} />}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {loading ? Array.from({ length: 4 }).map((_, i) => <div key={i} className="h-24 animate-pulse rounded-xl bg-slate-200" />)
          : cards?.map(([l, v, Icon, c]) => <Card key={l}><div className={`mb-3 inline-flex rounded-lg p-2 ${c}`}><Icon className="h-5 w-5" /></div><div className="text-2xl font-bold">{v ?? 0}</div><div className="text-xs text-slate-500">{l}</div></Card>)}</div>
      <Card><h2 className="mb-3 font-semibold">Today's Activity</h2>
        {loading ? <Skeleton /> : !data?.activity?.length ? <Empty text="No activity recorded today." /> :
          <Table heads={['Employee', 'Department', 'Status', 'Hours', 'Action']}>{data.activity.map((a) => (
            <tr key={a.employeeId}><td className="px-3 py-2 font-medium">{a.name}</td><td className="px-3 py-2">{a.department}</td><td className="px-3 py-2"><StatusBadge status={a.status} /></td>
              <td className="px-3 py-2">{a.hours ?? '—'}</td><td className="px-3 py-2">{a.logId ? <Link className="text-brand-600 hover:underline" to={`/logs/${a.logId}`}>View</Link> : <span className="text-slate-400">—</span>}</td></tr>))}</Table>}
      </Card></div>)
}
