import { useEffect, useState } from 'react'; import { useFieldArray, useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'
import { useNavigate, useParams, Link } from 'react-router-dom'; import toast from 'react-hot-toast'; import { Plus, Trash2, AlertTriangle } from 'lucide-react'
import { logsApi, adminApi, errMsg } from '../services/api'; import { useAuth } from '../store/auth'; import { fmtDate, todayStr } from '../utils/format'; import { Button, Card, Field, Spinner, ErrorBox } from '../components/ui'
const num = (msg) => z.number({ invalid_type_error: msg })
const schema = z.object({
  workSummary: z.string().trim().min(1, 'Work summary is required'),
  totalHours: num('Enter the hours').min(0.5, 'Minimum 0.5 hours').max(16, 'Maximum 16 hours'),
  challenges: z.string().optional(), nextDayPlan: z.string().optional(), remarks: z.string().optional(),
  tasks: z.array(z.object({ title: z.string().trim().min(1, 'Task title is required'), description: z.string().optional(), status: z.enum(['COMPLETED', 'IN_PROGRESS', 'BLOCKED']), hours: num('Enter the hours').min(0, 'Min 0').max(16, 'Max 16') })),
})
const blankTask = { title: '', description: '', status: 'COMPLETED', hours: 1 }
export default function LogForm() {
  const { id } = useParams(), nav = useNavigate(), admin = useAuth((s) => s.user?.role) === 'ADMIN', editing = !!id
  const [ready, setReady] = useState(false), [already, setAlready] = useState(false), [locked, setLocked] = useState(false), [err, setErr] = useState(''), [logDate, setLogDate] = useState(todayStr())
  const { register, control, handleSubmit, reset, watch, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema), defaultValues: { workSummary: '', totalHours: 8, challenges: '', nextDayPlan: '', remarks: '', tasks: [blankTask] } })
  const { fields, append, remove } = useFieldArray({ control, name: 'tasks' })
  useEffect(() => { (async () => { try {
    if (editing) { const l = await (admin ? adminApi.log(id) : logsApi.get(id)); reset({ ...l, challenges: l.challenges || '', nextDayPlan: l.nextDayPlan || '', remarks: l.remarks || '', tasks: l.tasks || [] }); setLogDate(l.date); setLocked(!admin && !l.editable) }
    else if (await logsApi.today()) setAlready(true)
  } catch (e) { setErr(errMsg(e)) } finally { setReady(true) } })() }, [id])
  const submit = async (v) => { try {
    let saved; if (editing) saved = await (admin ? adminApi.updateLog(id, v) : logsApi.update(id, v)); else saved = await logsApi.create(v)
    toast.success(editing ? 'Log updated successfully!' : saved.status === 'LATE' ? 'Log submitted (LATE)' : 'Log submitted successfully!'); nav(admin ? `/logs/${id}` : '/dashboard')
  } catch (e) { toast.error(errMsg(e)) } }
  if (!ready) return <Spinner />
  const w = watch(), taskSum = (w.tasks || []).reduce((a, t) => a + (Number(t.hours) || 0), 0), mismatch = (w.tasks || []).length > 0 && Math.abs(taskSum - (Number(w.totalHours) || 0)) > 1   // soft warning only (FR-LOG-003)
  const area = (n, label, ph) => <Field label={label} error={errors[n]?.message}><textarea rows={3} placeholder={ph} className="inp" disabled={locked} {...register(n)} /></Field>
  const off = locked || (already && !editing)
  return (
    <form onSubmit={handleSubmit(submit)} className="mx-auto max-w-3xl space-y-5"><h1 className="text-2xl font-bold">{editing ? 'Edit log' : "Submit today's log"}</h1>
      {err && <ErrorBox message={err} />}
      {already && !editing && <ErrorBox message="Today's log has already been submitted. You can edit it until the deadline." />}
      {locked && <ErrorBox message="The deadline has passed — this log is now read-only. Please contact your admin." />}
      <Card className="space-y-4">
        <Field label="Date"><input className="inp" readOnly disabled value={fmtDate(logDate, 'EEE, dd MMM yyyy')} /></Field>
        {area('workSummary', 'Work summary *', 'What did you work on today?')}
        <Field label="Total hours *" error={errors.totalHours?.message} hint="Between 0.5 and 16"><input type="number" step="0.5" className="inp" disabled={locked} {...register('totalHours', { valueAsNumber: true })} /></Field></Card>
      <Card className="space-y-3"><div className="flex items-center justify-between"><h2 className="font-semibold">Tasks</h2>
        <Button type="button" variant="ghost" disabled={locked} onClick={() => append(blankTask)}><Plus className="h-4 w-4" />Add task</Button></div>
        {mismatch && <div className="flex items-center gap-2 rounded-lg bg-amber-50 p-2 text-xs text-amber-700"><AlertTriangle className="h-4 w-4" />Task hours ({taskSum}) do not match the total hours. You can still submit.</div>}
        {fields.map((f, i) => (<div key={f.id} className="space-y-3 rounded-lg border border-slate-200 p-3">
          <div className="grid gap-3 sm:grid-cols-[1fr_9rem_6rem]">
            <Field label="Title" error={errors.tasks?.[i]?.title?.message}><input className="inp" disabled={locked} {...register(`tasks.${i}.title`)} /></Field>
            <Field label="Status"><select className="inp" disabled={locked} {...register(`tasks.${i}.status`)}><option value="COMPLETED">Completed</option><option value="IN_PROGRESS">In progress</option><option value="BLOCKED">Blocked</option></select></Field>
            <Field label="Hours" error={errors.tasks?.[i]?.hours?.message}><input type="number" step="0.5" className="inp" disabled={locked} {...register(`tasks.${i}.hours`, { valueAsNumber: true })} /></Field></div>
          <Field label="Description"><input className="inp" disabled={locked} {...register(`tasks.${i}.description`)} /></Field>
          {!locked && <button type="button" onClick={() => remove(i)} className="flex items-center gap-1 text-xs text-red-600"><Trash2 className="h-3 w-3" />Remove</button>}</div>))}</Card>
      <Card className="space-y-4">{area('challenges', 'Challenges (optional)')}{area('nextDayPlan', 'Next day plan (optional)')}{area('remarks', 'Remarks (optional)')}</Card>
      <div className="flex gap-3"><Button type="submit" loading={isSubmitting} disabled={off}>{editing ? 'Save changes' : 'Submit log'}</Button>
        <Link to={admin ? (id ? `/logs/${id}` : '/admin') : '/dashboard'} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancel</Link></div>
    </form>)
}
