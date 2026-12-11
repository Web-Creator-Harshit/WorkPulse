import { forwardRef, useEffect, useState } from 'react'; import { useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'; import toast from 'react-hot-toast'
import { Activity, Mail, Lock, User, Eye, EyeOff, CheckCircle2 } from 'lucide-react'
import { authApi, errMsg } from '../services/api'; import { useAuth } from '../store/auth'; import { Button, ErrorBox } from '../components/ui'

const signInSchema = z.object({ email: z.string().email('Enter a valid email address'), password: z.string().min(1, 'Password is required') })
const signUpSchema = z.object({
  name: z.string().trim().min(2, 'Name must be at least 2 characters').max(100, 'Name is too long'),
  email: z.string().email('Enter a valid email address'), password: z.string().min(8, 'Must be at least 8 characters').max(72, 'Maximum 72 characters'), confirm: z.string(),
}).refine((v) => v.password === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })

function useMedia(q) {
  const [m, setM] = useState(() => window.matchMedia(q).matches)
  useEffect(() => { const mq = window.matchMedia(q), h = (e) => setM(e.matches); mq.addEventListener('change', h); return () => mq.removeEventListener('change', h) }, [q])
  return m
}
const strength = (p = '') => [p.length >= 8, /[a-z]/.test(p) && /[A-Z]/.test(p), /\d/.test(p), /[^A-Za-z0-9]/.test(p)].filter(Boolean).length

const IconInput = forwardRef(function IconInput({ icon: Icon, error, right, ...p }, ref) {
  return (<div><div className="relative"><Icon className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
    <input ref={ref} className={`inp pl-10 ${right ? 'pr-10' : ''} ${error ? 'border-red-400' : ''}`} {...p} />{right}</div>
    {error && <p className="animate-fade-up mt-1 text-xs text-red-600">{error}</p>}</div>)
})
const EyeBtn = ({ show, onClick }) => <button type="button" tabIndex={-1} aria-label={show ? 'Hide password' : 'Show password'} onClick={onClick} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600">{show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button>
const Heading = ({ title, sub }) => <div className="animate-fade-up text-center"><Activity className="mx-auto h-9 w-9 text-brand-600" /><h1 className="mt-2 text-2xl font-bold">{title}</h1><p className="text-sm text-slate-500">{sub}</p></div>

function SignInForm({ notice, prefill, pad }) {
  const login = useAuth((s) => s.login), [err, setErr] = useState(''), [show, setShow] = useState(false)
  const { register, handleSubmit, setValue, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(signInSchema), defaultValues: { email: prefill || '' } })
  useEffect(() => { if (prefill) setValue('email', prefill) }, [prefill])
  const submit = async (v) => { setErr(''); try { const r = await authApi.login(v); login(r.token, r.user) } catch (e) { setErr(e.response?.status === 401 ? 'Invalid email or password.' : errMsg(e)) } }
  return (
    <form onSubmit={handleSubmit(submit)} noValidate className={`flex h-full flex-col justify-center gap-4 ${pad}`}>
      <Heading title="Welcome back" sub="Sign in to log your day" />
      {notice && <div className="animate-fade-up flex items-center gap-2 rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-700"><CheckCircle2 className="h-4 w-4 shrink-0" />{notice}</div>}
      {err && <ErrorBox message={err} />}
      <IconInput icon={Mail} type="email" autoComplete="email" placeholder="Email" error={errors.email?.message} {...register('email')} />
      <IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="current-password" placeholder="Password" error={errors.password?.message} right={<EyeBtn show={show} onClick={() => setShow(!show)} />} {...register('password')} />
      <Button type="submit" loading={isSubmitting} className="w-full">Sign in</Button>
    </form>)
}

function SignUpForm({ onRegistered, pad }) {
  const [err, setErr] = useState(''), [show, setShow] = useState(false)
  const { register, handleSubmit, watch, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(signUpSchema) })
  const score = strength(watch('password'))
  const submit = async (v) => { setErr(''); try { await authApi.register({ name: v.name.trim(), email: v.email.trim(), password: v.password }); toast.success('Account created successfully! Please sign in.'); onRegistered(v.email.trim()) } catch (e) { setErr(errMsg(e)) } }
  return (
    <form onSubmit={handleSubmit(submit)} noValidate className={`flex h-full flex-col justify-center gap-3 ${pad}`}>
      <Heading title="Create account" sub="Create your new account" />
      {err && <ErrorBox message={err} />}
      <IconInput icon={User} autoComplete="name" placeholder="Full name" error={errors.name?.message} {...register('name')} />
      <IconInput icon={Mail} type="email" autoComplete="email" placeholder="Email" error={errors.email?.message} {...register('email')} />
      <div><IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="new-password" placeholder="Password (min 8 characters)" error={errors.password?.message} right={<EyeBtn show={show} onClick={() => setShow(!show)} />} {...register('password')} />
        <div className="mt-2 flex gap-1">{[0, 1, 2, 3].map((i) => <span key={i} className={`h-1 flex-1 rounded-full transition-colors duration-300 ${i < score ? ['bg-red-400', 'bg-orange-400', 'bg-yellow-400', 'bg-green-500'][score - 1] : 'bg-slate-200'}`} />)}</div></div>
      <IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="new-password" placeholder="Confirm password" error={errors.confirm?.message} {...register('confirm')} />
      <Button type="submit" loading={isSubmitting} className="w-full">Sign up</Button>
    </form>)
}

export default function Login() {
  const [mode, setMode] = useState('signin'), [notice, setNotice] = useState(''), [prefill, setPrefill] = useState(''), desktop = useMedia('(min-width: 768px)'), signup = mode === 'signup'
  const go = (m) => { if (m === 'signup') setNotice(''); setMode(m) }
  const registered = (email) => { setPrefill(email); setNotice('Account created successfully! Please sign in with your email and password.'); setMode('signin') }
  const blob = (cls, delay) => <span className={`animate-float pointer-events-none absolute rounded-full ${cls}`} style={{ animationDelay: delay }} />
  return (
    <div className="auth-bg relative flex min-h-screen items-center justify-center overflow-hidden p-4">
      {blob('-left-16 top-10 h-64 w-64 bg-brand-500/20 blur-2xl', '0s')}{blob('-right-10 bottom-10 h-72 w-72 bg-indigo-400/20 blur-2xl', '2s')}
      {desktop ? (
        <div className="auth-card relative z-10 h-[620px] w-full max-w-4xl overflow-hidden rounded-3xl bg-white shadow-2xl">
          <div aria-hidden={signup} {...(signup ? { inert: '' } : {})} className={`absolute left-0 top-0 h-full w-1/2 transition-all duration-700 ease-in-out ${signup ? 'pointer-events-none z-10 translate-x-full opacity-0' : 'z-20 opacity-100'}`}><SignInForm notice={notice} prefill={prefill} pad="px-12" /></div>
          <div aria-hidden={!signup} {...(!signup ? { inert: '' } : {})} className={`absolute left-0 top-0 h-full w-1/2 transition-all duration-700 ease-in-out ${signup ? 'z-30 translate-x-full opacity-100' : 'pointer-events-none z-10 opacity-0'}`}><SignUpForm onRegistered={registered} pad="px-12" /></div>
          <div className={`absolute left-1/2 top-0 z-40 h-full w-1/2 overflow-hidden transition-transform duration-700 ease-in-out ${signup ? '-translate-x-full' : ''}`}>
            <div className="relative h-full overflow-hidden bg-gradient-to-br from-brand-600 via-brand-700 to-brand-900 text-white">
              {blob('-left-12 top-12 h-44 w-44 bg-white/10', '0s')}{blob('right-6 top-1/2 h-28 w-28 bg-white/10', '1.5s')}{blob('-bottom-10 left-1/3 h-52 w-52 bg-white/10', '3s')}
              <div key={mode} className="animate-fade-up relative flex h-full flex-col items-center justify-center gap-4 px-10 text-center">
                <Activity className="h-12 w-12 animate-pulse" />
                <h2 className="text-3xl font-bold">{signup ? 'Already have an account?' : 'New here?'}</h2>
                <p className="text-sm text-blue-100">{signup ? 'Sign in to your account and submit today\'s work log.' : 'Create an account and start submitting your daily work log.'}</p>
                <button onClick={() => go(signup ? 'signin' : 'signup')} className="mt-2 rounded-full border-2 border-white px-8 py-2 text-sm font-semibold transition hover:bg-white hover:text-brand-700">{signup ? 'Sign in' : 'Sign up'}</button>
              </div></div></div>
        </div>
      ) : (
        <div className="auth-card relative z-10 w-full max-w-md overflow-hidden rounded-3xl bg-white p-6 shadow-2xl">
          <div className="relative mb-6 grid grid-cols-2 rounded-full bg-slate-100 p-1 text-sm font-medium">
            <span className={`absolute inset-y-1 left-1 w-[calc(50%-4px)] rounded-full bg-brand-600 shadow transition-transform duration-300 ${signup ? 'translate-x-full' : ''}`} />
            <button type="button" onClick={() => go('signin')} className={`relative z-10 py-2 transition-colors ${signup ? 'text-slate-600' : 'text-white'}`}>Sign in</button>
            <button type="button" onClick={() => go('signup')} className={`relative z-10 py-2 transition-colors ${signup ? 'text-white' : 'text-slate-600'}`}>Sign up</button></div>
          <div key={mode} className="animate-fade-up">{signup ? <SignUpForm onRegistered={registered} pad="" /> : <SignInForm notice={notice} prefill={prefill} pad="" />}</div>
        </div>)}
    </div>)
}
