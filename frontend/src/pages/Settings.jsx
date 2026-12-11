import { useEffect } from 'react'; import { useForm } from 'react-hook-form'; import toast from 'react-hot-toast'; import { adminApi, errMsg } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { Button, Card, Field, Skeleton, ErrorBox } from '../components/ui'
export default function Settings() {
  const { data, loading, error, reload } = useFetch(adminApi.settings), { register, handleSubmit, reset, formState: { isSubmitting } } = useForm()
  useEffect(() => { if (data) reset(data) }, [data])
  const save = async (v) => { try { await adminApi.saveSettings({ deadlineTime: v.deadlineTime, allowLateSubmission: !!v.allowLateSubmission, reminderEnabled: !!v.reminderEnabled, reminderTime: v.reminderTime, digestThresholdPercent: Number(v.digestThresholdPercent) }); toast.success('Settings saved successfully'); reload() } catch (e) { toast.error(errMsg(e)) } }
  return (
    <div className="mx-auto max-w-xl space-y-4"><h1 className="text-2xl font-bold">Settings</h1>
      {error && <ErrorBox message={error} onRetry={reload} />}
      <Card>{loading ? <Skeleton rows={5} /> : <form onSubmit={handleSubmit(save)} className="space-y-4">
        <Field label="Daily log deadline" hint="Logs submitted after this time are marked LATE, and employees can no longer edit them."><input type="time" className="inp max-w-[10rem]" {...register('deadlineTime', { required: true })} /></Field>
        <label className="flex items-center gap-2 text-sm"><input type="checkbox" {...register('allowLateSubmission')} />Allow late submissions after the deadline</label>
        <hr />
        <label className="flex items-center gap-2 text-sm"><input type="checkbox" {...register('reminderEnabled')} />Send missing-log reminder emails (Mon–Fri)</label>
        <Field label="Reminder time"><input type="time" className="inp max-w-[10rem]" {...register('reminderTime', { required: true })} /></Field>
        <Field label="Admin alert threshold (%)" hint="If this percentage (or more) of employees have not submitted a log by the deadline, admins will be notified by email."><input type="number" min="0" max="100" className="inp max-w-[8rem]" {...register('digestThresholdPercent')} /></Field>
        <Button type="submit" loading={isSubmitting}>Save settings</Button></form>}</Card></div>)
}
