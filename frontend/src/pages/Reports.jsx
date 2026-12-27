import { useEffect, useState } from 'react'; import { format, startOfMonth, endOfMonth, subMonths } from 'date-fns'; import toast from 'react-hot-toast'; import { Download } from 'lucide-react'
import { adminApi, deptApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { Button, Card, Skeleton, Table, Empty, ErrorBox, Pagination } from '../components/ui'; import { PAGE_SIZE } from '../utils/format'
const ymd = (d) => format(d, 'yyyy-MM-dd')
export default function Reports() {
  const now = new Date(), [from, setFrom] = useState(ymd(startOfMonth(now))), [to, setTo] = useState(ymd(now)), [dept, setDept] = useState(''), [emp, setEmp] = useState(''), [busy, setBusy] = useState('')
  const depts = useFetch(deptApi.list), emps = useFetch(() => adminApi.employees({ size: 100 }))
  const params = { from, to, departmentId: dept || undefined, employeeId: emp || undefined }
  const { data, loading, error, reload } = useFetch(() => adminApi.report(params), [from, to, dept, emp])
  const [page, setPage] = useState(1); useEffect(() => { setPage(1) }, [from, to, dept, emp])
  const sum = (k) => data?.rows?.reduce((a, r) => a + Number(r[k]), 0) ?? 0
  const download = async (fmt) => { setBusy(fmt); try { const blob = await adminApi.exportReport(params, fmt); const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = `workpulse-report-${from}_${to}.${fmt}`; a.click(); URL.revokeObjectURL(url) }
    catch { toast.error('Export failed. Please try again.') } finally { setBusy('') } }
  const prev = subMonths(now, 1)
  return (
    <div className="space-y-4"><div className="flex flex-wrap items-center justify-between gap-3"><h1 className="text-2xl font-bold">Reports</h1>
      <div className="flex gap-2"><Button variant="ghost" loading={busy === 'xlsx'} onClick={() => download('xlsx')}><Download className="h-4 w-4" />Excel</Button><Button variant="ghost" loading={busy === 'pdf'} onClick={() => download('pdf')}><Download className="h-4 w-4" />PDF</Button></div></div>
      <Card><div className="mb-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-4"><input type="date" aria-label="From" className="inp" value={from} onChange={(e) => e.target.value && setFrom(e.target.value)} /><input type="date" aria-label="To" className="inp" value={to} onChange={(e) => e.target.value && setTo(e.target.value)} />
        <select className="inp" value={dept} onChange={(e) => setDept(e.target.value)}><option value="">All departments</option>{depts.data?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select>
        <select className="inp" value={emp} onChange={(e) => setEmp(e.target.value)}><option value="">All employees</option>{emps.data?.items?.map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}</select></div>
        <div className="mb-4 flex gap-2 text-sm"><button className="text-brand-600 hover:underline" onClick={() => { setFrom(ymd(startOfMonth(now))); setTo(ymd(now)) }}>This month</button><span className="text-slate-300">|</span>
          <button className="text-brand-600 hover:underline" onClick={() => { setFrom(ymd(startOfMonth(prev))); setTo(ymd(endOfMonth(prev))) }}>Last month</button></div>
        {error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.rows?.length ? <Empty text="No data found for the selected range." /> : <>
          <p className="mb-2 text-xs text-slate-500">Working days (Mon–Fri, up to today): {data.workingDays} · Total submitted {sum('submitted')} · Late {sum('late')} · Missing {sum('missing')} · Hours {sum('totalHours').toFixed(1)}</p>
          <Table heads={['Employee', 'Department', 'Working days', 'Submitted', 'Late', 'Missing', 'Total hrs', 'Avg hrs']}>{data.rows.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE).map((r) => (<tr key={r.employeeId}><td className="px-3 py-2 font-medium">{r.employee}</td><td className="px-3 py-2">{r.department || '—'}</td>
            <td className="px-3 py-2">{r.workingDays}</td><td className="px-3 py-2">{r.submitted}</td><td className="px-3 py-2">{r.late}</td><td className="px-3 py-2">{r.missing}</td><td className="px-3 py-2">{r.totalHours}</td><td className="px-3 py-2">{r.avgHours}</td></tr>))}</Table><Pagination page={page} total={data.rows.length} size={PAGE_SIZE} onChange={setPage} /></>}
      </Card></div>)
}
