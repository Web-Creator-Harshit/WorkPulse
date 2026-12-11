import { useState } from 'react'; import { adminApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate } from '../utils/format'
import { Card, Skeleton, Table, Pagination, Empty, ErrorBox } from '../components/ui'
const ACTIONS = ['LOGIN', 'LOGIN_FAILED', 'LOG_SUBMITTED', 'LOG_EDITED', 'LOG_DELETED', 'LOG_APPROVED', 'LOG_REJECTED', 'EMPLOYEE_CREATED', 'EMPLOYEE_UPDATED', 'EMPLOYEE_ACTIVATED', 'EMPLOYEE_DEACTIVATED', 'PASSWORD_RESET', 'PASSWORD_CHANGED', 'SETTINGS_UPDATED', 'REPORT_EXPORTED']
const SIZE = 20
export default function Audit() {
  const [f, setF] = useState({ userId: '', action: '', from: '', to: '' }), [page, setPage] = useState(1), set = (k) => (e) => { setF({ ...f, [k]: e.target.value }); setPage(1) }
  const emps = useFetch(() => adminApi.employees({ size: 100 }))
  const { data, loading, error, reload } = useFetch(() => adminApi.audit({ ...Object.fromEntries(Object.entries(f).filter(([, v]) => v)), page, size: SIZE }), [f, page])
  return (
    <div className="space-y-4"><h1 className="text-2xl font-bold">Audit trail</h1>
      <Card><div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <select className="inp" value={f.userId} onChange={set('userId')}><option value="">All users</option>{emps.data?.items?.map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}</select>
        <select className="inp" value={f.action} onChange={set('action')}><option value="">All actions</option>{ACTIONS.map((a) => <option key={a} value={a}>{a}</option>)}</select>
        <input type="date" aria-label="From" className="inp" value={f.from} onChange={set('from')} /><input type="date" aria-label="To" className="inp" value={f.to} onChange={set('to')} /></div>
        {error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.items?.length ? <Empty text="No audit entries found." /> :
          <Table heads={['When', 'User', 'Action', 'Entity', 'Details']}>{data.items.map((a) => (<tr key={a.id}><td className="whitespace-nowrap px-3 py-2">{fmtDate(a.timestamp, 'dd MMM yyyy, hh:mm a')}</td><td className="px-3 py-2">{a.userName || '—'}</td>
            <td className="px-3 py-2 font-mono text-xs">{a.action}</td><td className="px-3 py-2">{a.entity ? `${a.entity}${a.entityId ? ' #' + a.entityId : ''}` : '—'}</td><td className="px-3 py-2 text-slate-500">{a.details || ''}</td></tr>))}</Table>}
        <Pagination page={page} total={data?.total || 0} size={SIZE} onChange={setPage} /></Card></div>)
}
