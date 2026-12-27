import { useState } from 'react'; import { useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'; import toast from 'react-hot-toast'; import { Link } from 'react-router-dom'; import { Plus, Search, KeyRound, Pencil, Power, TrendingUp } from 'lucide-react'
import { adminApi, deptApi, errMsg } from '../services/api'; import { passwordRule } from '../utils/password'; import { useFetch } from '../hooks/useFetch'; import { PAGE_SIZE } from '../utils/format'
import { Button, Card, Field, Modal, Pagination, Skeleton, Table, StatusBadge, Empty, ErrorBox } from '../components/ui'
const base = { name: z.string().trim().min(2, 'Name must be at least 2 characters').max(100).regex(/^[^<>]*$/, 'Name must not contain < or >'), email: z.string().email('Enter a valid email address'), departmentId: z.string().optional(), role: z.enum(['EMPLOYEE', 'ADMIN']) }
const createSchema = z.object({ ...base, password: passwordRule }), editSchema = z.object(base)
function EmployeeForm({ emp, depts, onDone, onClose }) {
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(emp ? editSchema : createSchema),
    defaultValues: emp ? { name: emp.name, email: emp.email, departmentId: emp.departmentId ? String(emp.departmentId) : '', role: emp.role } : { role: 'EMPLOYEE', departmentId: '' } })
  const submit = async (v) => { const body = { ...v, departmentId: v.departmentId ? Number(v.departmentId) : null }
    try { emp ? await adminApi.updateEmployee(emp.id, body) : await adminApi.createEmployee(body); toast.success(emp ? 'Employee updated successfully' : 'Employee created successfully'); onDone() } catch (e) { toast.error(errMsg(e)) } }
  return (<Modal title={emp ? 'Edit employee' : 'Add employee'} onClose={onClose}><form onSubmit={handleSubmit(submit)} className="space-y-3">
    <Field label="Name" error={errors.name?.message}><input className="inp" {...register('name')} /></Field>
    <Field label="Email" error={errors.email?.message}><input className="inp" {...register('email')} /></Field>
    <Field label="Department (optional)"><select className="inp" {...register('departmentId')}><option value="">— None —</option>{depts?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select></Field>
    <Field label="Role"><select className="inp" {...register('role')}><option value="EMPLOYEE">Employee</option><option value="ADMIN">Admin</option></select></Field>
    {!emp && <Field label="Temporary password" error={errors.password?.message} hint="The employee must change it at first login. 8+ characters with upper-case, lower-case and a number."><input type="password" className="inp" {...register('password')} /></Field>}
    <Button type="submit" loading={isSubmitting} className="w-full">Save</Button></form></Modal>)
}
export default function Employees() {
  const [q, setQ] = useState(''), [dept, setDept] = useState(''), [status, setStatus] = useState(''), [page, setPage] = useState(1), [modal, setModal] = useState(null)
  const depts = useFetch(deptApi.list)
  const { data, loading, error, reload } = useFetch(() => adminApi.employees({ search: q || undefined, departmentId: dept || undefined, active: status ? status === 'ACTIVE' : undefined, page, size: PAGE_SIZE }), [q, dept, status, page])
  const toggle = async (e) => { if (!confirm(`${e.active ? 'Deactivate' : 'Activate'} ${e.name}?`)) return; try { await adminApi.setStatus(e.id, !e.active); toast.success('Status updated successfully'); reload() } catch (x) { toast.error(errMsg(x)) } }
  const reset = async (e) => { if (!confirm(`Reset the password for ${e.name}?`)) return; try { const r = await adminApi.resetPassword(e.id); toast.success(`Temporary password: ${r.temporaryPassword} (shown only once — the employee must change it at first login)`, { duration: 20000 }) } catch (x) { toast.error(errMsg(x)) } }
  return (
    <div className="space-y-4"><div className="flex items-center justify-between"><h1 className="text-2xl font-bold">Employees</h1><Button onClick={() => setModal({})}><Plus className="h-4 w-4" />Add employee</Button></div>
      <Card><div className="mb-4 grid gap-3 sm:grid-cols-3"><div className="relative"><Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" /><input placeholder="Search name or email" className="inp inp-icon" value={q} onChange={(e) => { setQ(e.target.value); setPage(1) }} /></div>
        <select className="inp" value={dept} onChange={(e) => { setDept(e.target.value); setPage(1) }}><option value="">All departments</option>{depts.data?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select>
        <select className="inp" value={status} onChange={(e) => { setStatus(e.target.value); setPage(1) }}><option value="">All status</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></div>
        {error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.items?.length ? <Empty text="No employees found." /> :
          <Table heads={['Name', 'Email', 'Job role', 'Department', 'Status', 'Actions']}>{data.items.map((e) => (<tr key={e.id}>
            <td className="px-3 py-2 font-medium">{e.name}</td><td className="px-3 py-2">{e.email}</td><td className="px-3 py-2">{e.jobRole || '—'}</td><td className="px-3 py-2">{e.department || '—'}</td><td className="px-3 py-2"><StatusBadge status={e.active ? 'ACTIVE' : 'INACTIVE'} /></td>
            <td className="px-3 py-2"><div className="flex gap-3 text-slate-600"><button title="Edit" onClick={() => setModal(e)}><Pencil className="h-4 w-4" /></button>
              <button title={e.active ? 'Deactivate' : 'Activate'} onClick={() => toggle(e)}><Power className="h-4 w-4" /></button><button title="Reset password" onClick={() => reset(e)}><KeyRound className="h-4 w-4" /></button><Link title="Performance" to={`/admin/employees/${e.id}/performance`}><TrendingUp className="h-4 w-4" /></Link></div></td></tr>))}</Table>}
        <Pagination page={page} total={data?.total || 0} size={PAGE_SIZE} onChange={setPage} /></Card>
      {modal && <EmployeeForm emp={modal.id ? modal : null} depts={depts.data} onClose={() => setModal(null)} onDone={() => { setModal(null); reload() }} />}
    </div>)
}
