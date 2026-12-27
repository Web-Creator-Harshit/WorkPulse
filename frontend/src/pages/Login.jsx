import { forwardRef, useCallback, useEffect, useState } from 'react'; import { useSearchParams } from 'react-router-dom'; import { useForm } from 'react-hook-form'; import { zodResolver } from '@hookform/resolvers/zod'; import { z } from 'zod'
import { Activity, Mail, Lock, Eye, EyeOff, User, Briefcase, ChevronDown, Info, Clock, BarChart3, ShieldCheck, WifiOff, RefreshCw, Send, UserCheck, LogIn } from 'lucide-react'
import { authApi, errMsg, pingBackend, API_BASE } from '../services/api'; import { useAuth } from '../store/auth'; import { Button, ErrorBox } from '../components/ui'; import { passwordRule, strength } from '../utils/password'; import { JOB_ROLES, jobRoleLabel } from '../utils/jobRoles'

const loginSchema = z.object({ email: z.string().trim().email('Enter a valid email address').max(150), password: z.string().min(1, 'Password is required').max(72) })
const signupSchema = z.object({
  name: z.string().trim().min(2, 'Enter your full name').max(100).regex(/^[^<>]*$/, 'Name must not contain < or >'), email: z.string().trim().email('Enter a valid email address').max(150),
  jobRole: z.string().min(1, 'Please select your role'), password: passwordRule, confirm: z.string() }).refine((v) => v.password === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })

/** Input with a leading icon. `inp-icon` / `inp-icon-r` reserve room for the icons so they never overlap the typed text. */
const IconInput = forwardRef(function IconInput({ icon: Icon, error, right, className = '', ...p }, ref) {
  return (<div><div className="relative"><Icon className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
    <input ref={ref} className={`inp inp-icon ${right ? 'inp-icon-r' : ''} ${error ? '!border-red-400' : ''} ${className}`} aria-invalid={!!error} {...p} />{right}</div>
    {error && <p className="mt-1 text-xs text-red-600">{error}</p>}</div>)
})
const PasswordToggle = ({ show, onToggle }) => <button type="button" tabIndex={-1} aria-label={show ? 'Hide password' : 'Show password'} onClick={onToggle} className="absolute right-3.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600">{show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button>
const BARS = ['bg-red-400', 'bg-orange-400', 'bg-yellow-400', 'bg-green-500']
function StrengthMeter({ value }) {
  const s = strength(value); if (!value) return null
  return (<div className="mt-2 flex items-center gap-2" aria-live="polite"><div className="flex flex-1 gap-1">{[0, 1, 2, 3].map((i) => <span key={i} className={`h-1.5 flex-1 rounded-full transition-colors duration-300 ${i < s ? BARS[Math.max(0, s - 1)] : 'bg-slate-200'}`} />)}</div>
    <span className="w-14 text-right text-xs text-slate-500">{['Weak', 'Weak', 'Fair', 'Good', 'Strong'][s]}</span></div>)
}
function BrandPanel({ mode }) {
  const signin = [[Clock, 'Log your day in minutes'], [BarChart3, 'See your progress and trends'], [ShieldCheck, 'Secure, role-based access']]
  const steps = [[Send, 'Request access', 'Enter your details and choose your role'], [UserCheck, 'Admin approval', 'Your administrator reviews the request'], [LogIn, 'Start logging', 'Sign in and submit your daily work log']]
  return (
    <div className="relative hidden overflow-hidden bg-gradient-to-br from-brand-700 via-indigo-600 to-violet-600 p-10 text-white md:flex md:flex-col md:justify-between">
      <div className="animate-float absolute -right-16 -top-16 h-56 w-56 rounded-full bg-white/10" /><div className="animate-float-slow absolute -bottom-20 -left-10 h-64 w-64 rounded-full bg-white/10" style={{ animationDelay: '1s' }} /><div className="animate-float absolute bottom-28 right-6 h-20 w-20 rounded-full bg-white/10" style={{ animationDelay: '2s' }} />
      <div className="relative flex items-center gap-2 text-xl font-bold"><Activity className="h-7 w-7" />WorkPulse</div>
      <div key={mode} className="relative animate-slide-in">
        <h2 className="whitespace-pre-line text-3xl font-bold leading-tight">{mode === 'signin' ? 'Track your work.\nOwn your day.' : 'Join your team on WorkPulse'}</h2>
        <p className="mt-2 text-sm text-blue-100">{mode === 'signin' ? 'Sign in to submit today’s work log and keep your team in the loop.' : 'New here? Request access in three simple steps.'}</p>
        <ul className="mt-6 space-y-4">{(mode === 'signin' ? signin.map(([I, t]) => [I, t]) : steps).map(([I, t, d], i) => (
          <li key={t} className="flex items-start gap-3 animate-slide-in" style={{ animationDelay: `${i * 90}ms` }}><span className="rounded-lg bg-white/15 p-2"><I className="h-4 w-4" /></span><span><span className="block text-sm font-semibold">{mode === 'signup' ? `${i + 1}. ${t}` : t}</span>{d && <span className="block text-xs text-blue-100">{d}</span>}</span></li>))}</ul>
      </div>
      <p className="relative text-xs text-blue-200">© WorkPulse · Employee daily activity & work log management</p>
    </div>)
}
function BackendBanner({ onRetry, checking }) {
  let origin = API_BASE; try { origin = new URL(API_BASE).origin } catch { /* keep as is */ }
  return (<div className="rounded-xl border border-amber-300 bg-amber-50 p-3 text-sm text-amber-900" role="alert"><div className="flex items-center gap-2 font-medium"><WifiOff className="h-4 w-4 shrink-0" />Can’t reach the server at {origin}</div>
    <ol className="mt-1 list-decimal space-y-0.5 pl-9 text-xs"><li>Start PostgreSQL (e.g. <code>docker compose up -d db</code> in the backend folder).</li><li>Start the backend (<code>start-backend.bat</code>, or <code>mvn spring-boot:run</code>).</li><li>Open <code>{origin}/actuator/health</code> – it should show <code>UP</code>.</li></ol>
    <button type="button" onClick={onRetry} disabled={checking} className="mt-2 inline-flex items-center gap-1 text-xs font-semibold underline disabled:opacity-60"><RefreshCw className={`h-3 w-3 ${checking ? 'animate-spin' : ''}`} />Check again</button></div>)
}
function SignInForm({ onSwitch, notice, serverUp, recheck }) {
  const login = useAuth((s) => s.login), [err, setErr] = useState(null), [show, setShow] = useState(false)
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(loginSchema) })
  // 401: the backend answers identically for unknown email and wrong password (no account enumeration). 403: correct password but request pending / rejected / deactivated.
  const submit = async (v) => { setErr(null); try { const r = await authApi.login(v); login(r.token, r.user) } catch (e) {
    const st = e.response?.status; if (!e.response) recheck(); setErr({ text: st === 401 ? 'Invalid email or password.' : errMsg(e), tone: st === 403 ? 'info' : 'error' }) } }
  return (
    <form onSubmit={handleSubmit(submit)} noValidate className="animate-slide-in space-y-4">
      <div><h1 className="text-2xl font-bold text-slate-900">Welcome back</h1><p className="text-sm text-slate-500">Sign in to log your day</p></div>
      {notice && !err && <div className="flex items-center gap-2 rounded-lg border border-blue-200 bg-blue-50 p-3 text-sm text-blue-700"><Info className="h-4 w-4 shrink-0" />{notice}</div>}
      {err && (err.tone === 'info' ? <div className="flex items-start gap-2 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-800"><Info className="mt-0.5 h-4 w-4 shrink-0" />{err.text}</div> : <ErrorBox message={err.text} />)}
      {serverUp === false && <BackendBanner onRetry={recheck} />}
      <IconInput icon={Mail} type="email" autoComplete="username" placeholder="Email address" error={errors.email?.message} {...register('email')} />
      <IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="current-password" placeholder="Password" error={errors.password?.message} right={<PasswordToggle show={show} onToggle={() => setShow(!show)} />} {...register('password')} />
      <Button type="submit" loading={isSubmitting} className="w-full !py-2.5">Sign in</Button>
      <p className="text-center text-sm text-slate-500">New here? <button type="button" onClick={onSwitch} className="font-semibold text-brand-600 hover:underline">Create an account</button></p>
    </form>)
}
function SignUpForm({ onSwitch, onDone, serverUp, recheck }) {
  const [err, setErr] = useState(''), [show, setShow] = useState(false)
  const { register, handleSubmit, watch, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(signupSchema), defaultValues: { jobRole: '' } })
  const submit = async ({ name, email, password, jobRole }) => { setErr(''); try { await authApi.signup({ name, email, password, jobRole }); onDone(jobRole) } catch (e) { if (!e.response) recheck(); setErr(errMsg(e)) } }
  return (
    <form onSubmit={handleSubmit(submit)} noValidate className="animate-slide-in space-y-3.5">
      <div><h1 className="text-2xl font-bold text-slate-900">Create your account</h1><p className="text-sm text-slate-500">An administrator approves new accounts before you can sign in</p></div>
      {err && <ErrorBox message={err} />}{serverUp === false && <BackendBanner onRetry={recheck} />}
      <IconInput icon={User} type="text" autoComplete="name" placeholder="Full name" error={errors.name?.message} {...register('name')} />
      <IconInput icon={Mail} type="email" autoComplete="email" placeholder="Work email" error={errors.email?.message} {...register('email')} />
      <div><div className="relative"><Briefcase className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
        <select className={`inp inp-icon inp-icon-r appearance-none ${errors.jobRole ? '!border-red-400' : ''}`} aria-label="Your role" {...register('jobRole')}><option value="">Select your role</option>{JOB_ROLES.map(([c, l]) => <option key={c} value={c}>{l}</option>)}</select>
        <ChevronDown className="pointer-events-none absolute right-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" /></div>{errors.jobRole && <p className="mt-1 text-xs text-red-600">{errors.jobRole.message}</p>}</div>
      <div><IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="new-password" placeholder="Password" error={errors.password?.message} right={<PasswordToggle show={show} onToggle={() => setShow(!show)} />} {...register('password')} />
        <StrengthMeter value={watch('password')} />{!errors.password && <p className="mt-1 text-xs text-slate-500">8+ characters with upper-case, lower-case and a number.</p>}</div>
      <IconInput icon={Lock} type={show ? 'text' : 'password'} autoComplete="new-password" placeholder="Confirm password" error={errors.confirm?.message} {...register('confirm')} />
      <Button type="submit" loading={isSubmitting} className="w-full !py-2.5">Request access</Button>
      <p className="text-center text-sm text-slate-500">Already have an account? <button type="button" onClick={onSwitch} className="font-semibold text-brand-600 hover:underline">Sign in</button></p>
    </form>)
}
function Submitted({ role, onBack }) {
  return (
    <div className="animate-slide-in flex flex-col items-center py-6 text-center">
      <span className="animate-pop animate-pulse-ring flex h-20 w-20 items-center justify-center rounded-full bg-green-100"><svg viewBox="0 0 24 24" className="h-10 w-10 text-green-600" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"><path className="check-draw" d="M5 12.5l4.5 4.5L19 7.5" /></svg></span>
      <h1 className="mt-5 text-2xl font-bold text-slate-900">Request sent!</h1>
      <p className="mt-2 max-w-xs text-sm text-slate-600">Your request to join as <span className="font-semibold">{jobRoleLabel(role)}</span> has been sent to the administrator. You can sign in as soon as it is approved.</p>
      <Button className="mt-6 w-full max-w-xs !py-2.5" onClick={onBack}>Back to sign in</Button></div>)
}
export default function Login() {
  const [mode, setMode] = useState('signin'), [submittedRole, setSubmittedRole] = useState(null), [serverUp, setServerUp] = useState(null), [params] = useSearchParams()
  const recheck = useCallback(() => { setServerUp(null); return pingBackend().then(setServerUp) }, [])
  useEffect(() => { recheck() }, [recheck])
  const switchTo = (m) => { setSubmittedRole(null); setMode(m) }
  return (
    <div className="auth-bg relative flex min-h-screen items-center justify-center overflow-hidden p-4">
      <div className="animate-float pointer-events-none absolute -left-24 top-10 h-72 w-72 rounded-full bg-brand-500/20 blur-3xl" /><div className="animate-float-slow pointer-events-none absolute -right-24 bottom-0 h-80 w-80 rounded-full bg-violet-500/20 blur-3xl" />
      <div className="auth-card relative z-10 grid w-full max-w-4xl overflow-hidden rounded-3xl bg-white shadow-2xl md:grid-cols-2">
        <BrandPanel mode={mode} />
        <div className="p-6 sm:p-10">
          <div className="mb-3 flex items-center gap-2 text-lg font-bold text-brand-700 md:hidden"><Activity className="h-6 w-6" />WorkPulse</div>
          {!submittedRole && (
            <div className="relative mb-6 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-sm font-medium" role="tablist">
              <span aria-hidden className="absolute inset-y-1 left-1 rounded-lg bg-white shadow transition-transform duration-300 ease-out" style={{ width: 'calc(50% - 4px)', transform: mode === 'signup' ? 'translateX(100%)' : 'none' }} />
              <button type="button" role="tab" aria-selected={mode === 'signin'} onClick={() => switchTo('signin')} className={`relative z-10 rounded-lg py-2 transition-colors ${mode === 'signin' ? 'text-brand-700' : 'text-slate-500'}`}>Sign in</button>
              <button type="button" role="tab" aria-selected={mode === 'signup'} onClick={() => switchTo('signup')} className={`relative z-10 rounded-lg py-2 transition-colors ${mode === 'signup' ? 'text-brand-700' : 'text-slate-500'}`}>Sign up</button></div>)}
          {submittedRole ? <Submitted role={submittedRole} onBack={() => switchTo('signin')} />
            : mode === 'signin' ? <SignInForm key="in" onSwitch={() => switchTo('signup')} notice={params.get('expired') ? 'Your session has expired. Please sign in again.' : ''} serverUp={serverUp} recheck={recheck} />
            : <SignUpForm key="up" onSwitch={() => switchTo('signin')} onDone={setSubmittedRole} serverUp={serverUp} recheck={recheck} />}
        </div></div></div>)
}
