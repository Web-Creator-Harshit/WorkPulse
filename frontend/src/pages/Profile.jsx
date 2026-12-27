import { useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'; import toast from 'react-hot-toast'; import { useNavigate } from 'react-router-dom'; import { ShieldAlert } from 'lucide-react'
import { authApi, errMsg } from '../services/api'; import { useAuth } from '../store/auth'; import { Button, Card, Field } from '../components/ui'; import { passwordRule } from '../utils/password'
const schema = z.object({ currentPassword: z.string().min(1, 'Current password is required').max(72), newPassword: passwordRule, confirm: z.string() })
  .refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })
  .refine((v) => v.newPassword !== v.currentPassword, { path: ['newPassword'], message: 'Must differ from the current password' })
export default function Profile() {
  const user = useAuth((s) => s.user), login = useAuth((s) => s.login), nav = useNavigate(), forced = !!user?.mustChangePassword
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })
  const submit = async ({ currentPassword, newPassword }) => {
    try { const r = await authApi.changePassword({ currentPassword, newPassword }); login(r.token, r.user); toast.success('Password changed successfully'); reset(); if (forced) nav(r.user.role === 'ADMIN' ? '/admin' : '/dashboard', { replace: true }) }   // the old token is revoked; r.token replaces it
    catch (e) { toast.error(errMsg(e)) } }
  return (
    <div className="mx-auto max-w-xl space-y-5"><h1 className="text-2xl font-bold">Profile</h1>
      {forced && <div className="flex items-start gap-3 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-800"><ShieldAlert className="mt-0.5 h-4 w-4 shrink-0" /><span>For security, you must choose a new password before you can use WorkPulse.</span></div>}
      <Card className="space-y-1 text-sm"><div className="text-lg font-semibold">{user?.name}</div><div className="text-slate-600">{user?.email}</div><div className="text-slate-600">{user?.department} · {user?.role}</div></Card>
      <Card><h2 className="mb-3 font-semibold">Change password</h2><form onSubmit={handleSubmit(submit)} className="space-y-3" noValidate>
        <Field label="Current password" error={errors.currentPassword?.message}><input type="password" autoComplete="current-password" className="inp" {...register('currentPassword')} /></Field>
        <Field label="New password" error={errors.newPassword?.message} hint="8-72 characters with an upper-case letter, a lower-case letter and a number."><input type="password" autoComplete="new-password" className="inp" {...register('newPassword')} /></Field>
        <Field label="Confirm new password" error={errors.confirm?.message}><input type="password" autoComplete="new-password" className="inp" {...register('confirm')} /></Field>
        <Button type="submit" loading={isSubmitting}>Update password</Button></form></Card></div>)
}
