import { Link, useNavigate, useParams } from 'react-router-dom'; import toast from 'react-hot-toast'; import { logsApi, adminApi, errMsg } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { useAuth } from '../store/auth'; import { fmtDate } from '../utils/format'
import { Button, Card, Skeleton, ErrorBox, StatusBadge } from '../components/ui'
const Sec = ({ t, v }) => v ? <div><div className="text-xs font-medium text-slate-500">{t}</div><p className="whitespace-pre-wrap text-sm">{v}</p></div> : null
export default function LogDetail() {
  const { id } = useParams(), nav = useNavigate(), admin = useAuth((s) => s.user?.role) === 'ADMIN'
  const { data: l, loading, error, reload } = useFetch(() => (admin ? adminApi.log(id) : logsApi.get(id)), [id])
  if (loading) return <Skeleton rows={6} />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  const act = async (fn, ok, after) => { try { await fn(); toast.success(ok); after ? after() : reload() } catch (e) { toast.error(errMsg(e)) } }
  const del = () => confirm('Delete this log? (Soft delete — it will remain in the audit trail.)') && act(() => adminApi.deleteLog(id), 'Log deleted', () => nav('/admin/logs'))
  const reject = () => { const reason = prompt('Reason for rejection (optional):'); if (reason !== null) act(() => adminApi.reject(id, reason), 'Log rejected') }
  return (
    <div className="mx-auto max-w-3xl space-y-4"><div className="flex flex-wrap items-start justify-between gap-3"><div><h1 className="text-2xl font-bold">{fmtDate(l.date, 'EEEE, dd MMM yyyy')}</h1>
      <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-slate-500">{admin && <span>{l.employeeName} · {l.department || 'No department'} ·</span>}Submitted {fmtDate(l.submittedAt, 'dd MMM, hh:mm a')} <StatusBadge status={l.status} /><StatusBadge status={l.reviewStatus} /></p></div>
      <div className="flex flex-wrap gap-2">{admin ? <>{l.reviewStatus !== 'APPROVED' && <Button onClick={() => act(() => adminApi.approve(id), 'Log approved')}>Approve</Button>}{l.reviewStatus !== 'REJECTED' && <Button variant="ghost" onClick={reject}>Reject</Button>}
        <Link to={`/admin/logs/${id}/edit`} className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm">Edit</Link><Button variant="danger" onClick={del}>Delete</Button></>
        : l.editable ? <Link to={`/logs/${id}/edit`} className="rounded-lg bg-brand-600 px-4 py-2 text-sm text-white">Edit</Link> : <span className="text-xs text-slate-500">Read-only (deadline has passed)</span>}</div></div>
      {l.reviewStatus === 'REJECTED' && <ErrorBox message={`An admin rejected this log${l.reviewReason ? `: ${l.reviewReason}` : '.'}${!admin && l.editable ? ' You can edit and resubmit it before the deadline.' : ''}`} />}
      <Card className="space-y-4"><div className="text-sm"><b>{l.totalHours}</b> hours</div><Sec t="Work summary" v={l.workSummary} /><Sec t="Challenges" v={l.challenges} /><Sec t="Next day plan" v={l.nextDayPlan} /><Sec t="Remarks" v={l.remarks} /></Card>
      {!!l.tasks?.length && <Card><h2 className="mb-3 font-semibold">Tasks</h2><ul className="divide-y divide-slate-100">{l.tasks.map((t, i) => (
        <li key={i} className="flex items-start justify-between gap-3 py-2"><div><div className="text-sm font-medium">{t.title}</div><div className="text-xs text-slate-500">{t.description}</div></div>
          <div className="flex shrink-0 items-center gap-2"><StatusBadge status={t.status} /><span className="text-sm">{t.hours}h</span></div></li>))}</ul></Card>}
    </div>)
}
