import { useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'; import toast from 'react-hot-toast'
import { authApi, errMsg } from '../services/api'; import { useAuth } from '../store/auth'; import { Button, Card, Field } from '../components/ui'
const schema = z.object({ currentPassword: z.string().min(1, 'Current password is required'), newPassword: z.string().min(8, 'Must be at least 8 characters'), confirm: z.string() })
  .refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })
export default function Profile() {
  const user = useAuth((s) => s.user), { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })
  const submit = async ({ currentPassword, newPassword }) => { try { await authApi.changePassword({ currentPassword, newPassword }); toast.success('Password changed successfully'); reset() } catch (e) { toast.error(errMsg(e)) } }
  return (
    <div className="mx-auto max-w-xl space-y-5"><h1 className="text-2xl font-bold">Profile</h1>
      <Card className="space-y-1 text-sm"><div className="text-lg font-semibold">{user?.name}</div><div className="text-slate-600">{user?.email}</div><div className="text-slate-600">{user?.department} · {user?.role}</div></Card>
      <Card><h2 className="mb-3 font-semibold">Change password</h2><form onSubmit={handleSubmit(submit)} className="space-y-3">
        <Field label="Current password" error={errors.currentPassword?.message}><input type="password" className="inp" {...register('currentPassword')} /></Field>
        <Field label="New password" error={errors.newPassword?.message}><input type="password" className="inp" {...register('newPassword')} /></Field>
        <Field label="Confirm new password" error={errors.confirm?.message}><input type="password" className="inp" {...register('confirm')} /></Field>
        <Button type="submit" loading={isSubmitting}>Update password</Button></form></Card></div>)
}
