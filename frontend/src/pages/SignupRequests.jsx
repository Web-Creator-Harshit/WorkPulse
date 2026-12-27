import { useState } from 'react'; import toast from 'react-hot-toast'; import { Check, X, UserPlus } from 'lucide-react'
import { adminApi, deptApi, errMsg } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate, PAGE_SIZE } from '../utils/format'
import { Button, Card, Skeleton, Table, Empty, ErrorBox, Pagination, StatusBadge, Modal } from '../components/ui'
const TABS = [['PENDING', 'Pending'], ['APPROVED', 'Approved'], ['REJECTED', 'Rejected'], ['', 'All']]
function Review({ req, type, depts, onClose, onDone }) {
  const [dept, setDept] = useState(''), [reason, setReason] = useState(''), [busy, setBusy] = useState(false), approve = type === 'approve'
  const go = async () => { setBusy(true); try { if (approve) await adminApi.approveSignup(req.id, dept || null); else await adminApi.rejectSignup(req.id, reason.trim() || null); toast.success(approve ? `Account created for ${req.name}` : 'Request rejected'); onDone() } catch (e) { toast.error(errMsg(e)); setBusy(false) } }
  return (
    <Modal title={approve ? 'Approve sign-up request' : 'Reject sign-up request'} onClose={onClose}>
      <div className="mb-4 rounded-lg bg-slate-50 p-3 text-sm"><div className="font-medium">{req.name}</div><div className="text-slate-600">{req.email}</div><div className="text-slate-600">Requested role: <span className="font-medium">{req.jobRole}</span></div></div>
      {approve ? <div className="space-y-3"><label className="block"><span className="mb-1 block text-sm font-medium text-slate-700">Department (optional)</span>
        <select className="inp" value={dept} onChange={(e) => setDept(e.target.value)}><option value="">No department</option>{depts?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select></label>
        <p className="text-xs text-slate-500">An Employee account is created with the password the person chose. The job role is only a label — admin rights can be granted separately from the Employees page.</p></div>
        : <label className="block"><span className="mb-1 block text-sm font-medium text-slate-700">Reason (optional)</span><textarea className="inp" rows={3} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} /></label>}
      <div className="mt-5 flex justify-end gap-2"><Button variant="ghost" onClick={onClose}>Cancel</Button><Button variant={approve ? 'primary' : 'danger'} loading={busy} onClick={go}>{approve ? 'Approve & create account' : 'Reject request'}</Button></div>
    </Modal>)
}
export default function SignupRequests() {
  const [status, setStatus] = useState('PENDING'), [page, setPage] = useState(1), [modal, setModal] = useState(null), depts = useFetch(deptApi.list)
  const { data, loading, error, reload } = useFetch(() => adminApi.signups({ status: status || undefined, page, size: PAGE_SIZE }), [status, page])
  return (
    <div className="space-y-4"><div className="flex flex-wrap items-center justify-between gap-3"><h1 className="flex items-center gap-2 text-2xl font-bold"><UserPlus className="h-6 w-6 text-brand-600" />Sign-up requests</h1>
      <div className="flex rounded-lg bg-slate-100 p-1 text-sm">{TABS.map(([v, l]) => <button key={l} onClick={() => { setStatus(v); setPage(1) }} className={`rounded-md px-3 py-1.5 transition ${status === v ? 'bg-white font-medium shadow-sm' : 'text-slate-600 hover:text-slate-900'}`}>{l}</button>)}</div></div>
      <Card>{error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.items?.length ? <Empty text={status === 'PENDING' ? 'No requests are waiting for approval.' : 'No requests found.'} /> :
          <Table heads={['Name', 'Email', 'Job role', 'Requested', 'Status', 'Actions']}>{data.items.map((r) => (<tr key={r.id}>
            <td className="px-3 py-2 font-medium">{r.name}</td><td className="px-3 py-2">{r.email}</td><td className="px-3 py-2">{r.jobRole}</td><td className="px-3 py-2 whitespace-nowrap">{fmtDate(r.createdAt, 'dd MMM yyyy, hh:mm a')}</td>
            <td className="px-3 py-2"><StatusBadge status={r.status} />{r.status !== 'PENDING' && r.reviewedBy && <div className="mt-1 text-xs text-slate-500">by {r.reviewedBy}</div>}{r.reviewReason && <div className="mt-1 max-w-[14rem] text-xs text-slate-500">{r.reviewReason}</div>}</td>
            <td className="px-3 py-2">{r.status === 'PENDING' ? <div className="flex gap-2"><Button className="!px-3 !py-1.5" onClick={() => setModal({ type: 'approve', req: r })}><Check className="h-4 w-4" />Approve</Button>
              <Button variant="ghost" className="!px-3 !py-1.5" onClick={() => setModal({ type: 'reject', req: r })}><X className="h-4 w-4" />Reject</Button></div> : <span className="text-slate-400">—</span>}</td></tr>))}</Table>}
        <Pagination page={page} total={data?.total || 0} size={PAGE_SIZE} onChange={setPage} /></Card>
      {modal && <Review {...modal} depts={depts.data} onClose={() => setModal(null)} onDone={() => { setModal(null); reload() }} />}</div>)
}
