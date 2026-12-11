import { useState } from 'react'; import { Link } from 'react-router-dom'; import { adminApi, deptApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate, todayStr, PAGE_SIZE } from '../utils/format'
import { Card, Skeleton, Table, Pagination, Empty, ErrorBox, StatusBadge } from '../components/ui'
function Missing() {
  const [date, setDate] = useState(todayStr()), { data, loading, error, reload } = useFetch(() => adminApi.missing(date), [date])
  return (<Card><div className="mb-4 flex items-center gap-3"><input type="date" className="inp max-w-[11rem]" value={date} max={todayStr()} onChange={(e) => e.target.value && setDate(e.target.value)} /><span className="text-sm text-slate-500">{data ? `${data.length} employee(s) have not submitted a log` : ''}</span></div>
    {error && <ErrorBox message={error} onRetry={reload} />}
    {loading ? <Skeleton /> : !data?.length ? <Empty text="All employees have submitted their logs." /> : <Table heads={['Employee', 'Email', 'Department', 'Status']}>{data.map((m) => <tr key={m.id}><td className="px-3 py-2 font-medium">{m.name}</td><td className="px-3 py-2">{m.email}</td><td className="px-3 py-2">{m.department || '—'}</td><td className="px-3 py-2"><StatusBadge status="MISSING" /></td></tr>)}</Table>}</Card>)
}
export default function AllLogs() {
  const [tab, setTab] = useState('logs'), [f, setF] = useState({ from: '', to: '', employeeId: '', departmentId: '', status: '' }), [page, setPage] = useState(1)
  const depts = useFetch(deptApi.list), emps = useFetch(() => adminApi.employees({ size: 100 }))
  const set = (k) => (e) => { setF({ ...f, [k]: e.target.value }); setPage(1) }
  const { data, loading, error, reload } = useFetch(() => adminApi.logs({ ...Object.fromEntries(Object.entries(f).filter(([, v]) => v)), page, size: PAGE_SIZE }), [f, page])
  const tabBtn = (k, l) => <button onClick={() => setTab(k)} className={`rounded-lg px-4 py-1.5 text-sm font-medium ${tab === k ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 border border-slate-300'}`}>{l}</button>
  return (
    <div className="space-y-4"><h1 className="text-2xl font-bold">Daily Logs</h1><div className="flex gap-2">{tabBtn('logs', 'All logs')}{tabBtn('missing', 'Missing logs')}</div>
      {tab === 'missing' ? <Missing /> : <Card><div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
        <select className="inp" value={f.employeeId} onChange={set('employeeId')}><option value="">All employees</option>{emps.data?.items?.map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}</select>
        <select className="inp" value={f.departmentId} onChange={set('departmentId')}><option value="">All departments</option>{depts.data?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select>
        <select className="inp" value={f.status} onChange={set('status')}><option value="">All status</option><option value="ON_TIME">On time</option><option value="LATE">Late</option></select>
        <input type="date" aria-label="From" className="inp" value={f.from} onChange={set('from')} /><input type="date" aria-label="To" className="inp" value={f.to} onChange={set('to')} /></div>
        {error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.items?.length ? <Empty text="No logs match the selected filters." /> :
          <Table heads={['Date', 'Employee', 'Department', 'Hours', 'Status', 'Review', '']}>{data.items.map((l) => (<tr key={l.id}><td className="px-3 py-2">{fmtDate(l.date)}</td><td className="px-3 py-2 font-medium">{l.employeeName}</td>
            <td className="px-3 py-2">{l.department || '—'}</td><td className="px-3 py-2">{l.totalHours}</td><td className="px-3 py-2"><StatusBadge status={l.status} /></td><td className="px-3 py-2"><StatusBadge status={l.reviewStatus} /></td><td className="px-3 py-2"><Link className="text-brand-600 hover:underline" to={`/logs/${l.id}`}>View</Link></td></tr>))}</Table>}
        <Pagination page={page} total={data?.total || 0} size={PAGE_SIZE} onChange={setPage} /></Card>}</div>)
}
