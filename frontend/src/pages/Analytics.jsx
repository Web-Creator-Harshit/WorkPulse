import { useState } from 'react'; import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis, BarChart, Bar } from 'recharts'; import { CheckCircle2, Clock, AlarmClock, ClipboardCheck } from 'lucide-react'
import { adminApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate } from '../utils/format'; import { Card, Skeleton, ErrorBox, Empty, Table } from '../components/ui'
const pct = (a, b) => (b ? Math.round((a / b) * 1000) / 10 : 0)
export default function Analytics() {
  const [days, setDays] = useState(30), { data, loading, error, reload } = useFetch(() => adminApi.analytics(days), [days])
  const s = data?.summary, daily = (data?.daily || []).map((p) => ({ date: fmtDate(p.date, 'dd MMM'), 'Submission rate %': pct(p.submitted, p.expected), 'Late rate %': pct(p.late, p.submitted) }))
  const depts = (data?.departments || []).map((d) => ({ name: d.department, 'Submission rate %': Number(d.submissionRate), 'Late rate %': Number(d.lateRate), avgHours: Number(d.avgHours) }))
  const cards = s && [['Submission rate', `${s.submissionRate}%`, CheckCircle2, 'text-green-600 bg-green-50'], ['Late rate', `${s.lateRate}%`, AlarmClock, 'text-orange-600 bg-orange-50'], ['Average hours / log', s.avgHours, Clock, 'text-indigo-600 bg-indigo-50'], ['Logs awaiting review', s.pendingReviews, ClipboardCheck, 'text-brand-600 bg-brand-50']]
  return (
    <div className="space-y-5"><div className="flex flex-wrap items-center justify-between gap-3"><h1 className="text-2xl font-bold">Analytics</h1>
      <select aria-label="Period" className="inp max-w-[11rem]" value={days} onChange={(e) => setDays(Number(e.target.value))}>{[7, 14, 30, 60, 90].map((d) => <option key={d} value={d}>Last {d} days</option>)}</select></div>
      {error && <ErrorBox message={error} onRetry={reload} />}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">{loading ? Array.from({ length: 4 }).map((_, i) => <div key={i} className="h-24 animate-pulse rounded-xl bg-slate-200" />)
        : cards?.map(([l, v, Icon, c]) => <Card key={l}><div className={`mb-3 inline-flex rounded-lg p-2 ${c}`}><Icon className="h-5 w-5" /></div><div className="text-2xl font-bold">{v}</div><div className="text-xs text-slate-500">{l}</div></Card>)}</div>
      <Card><h2 className="mb-1 font-semibold">Submission and late rate by day</h2><p className="mb-3 text-xs text-slate-500">Completed working days only (Mon–Fri). Today counts once the deadline has passed.</p>
        {loading ? <Skeleton rows={4} /> : !daily.length ? <Empty text="No completed working days in this period." /> :
          <div className="h-72 w-full"><ResponsiveContainer><LineChart data={daily} margin={{ top: 5, right: 10, left: -15, bottom: 0 }}><CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" /><XAxis dataKey="date" tick={{ fontSize: 11 }} minTickGap={16} /><YAxis domain={[0, 100]} tick={{ fontSize: 11 }} unit="%" /><Tooltip /><Legend />
            <Line type="monotone" dataKey="Submission rate %" stroke="#2563eb" strokeWidth={2} dot={false} /><Line type="monotone" dataKey="Late rate %" stroke="#ea580c" strokeWidth={2} dot={false} /></LineChart></ResponsiveContainer></div>}</Card>
      <Card><h2 className="mb-3 font-semibold">Department comparison</h2>
        {loading ? <Skeleton rows={4} /> : !depts.length ? <Empty text="No departments with active employees." /> : <>
          <div className="h-64 w-full"><ResponsiveContainer><BarChart data={depts} margin={{ top: 5, right: 10, left: -15, bottom: 0 }}><CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" /><XAxis dataKey="name" tick={{ fontSize: 11 }} /><YAxis domain={[0, 100]} tick={{ fontSize: 11 }} unit="%" /><Tooltip /><Legend />
            <Bar dataKey="Submission rate %" fill="#2563eb" radius={[4, 4, 0, 0]} /><Bar dataKey="Late rate %" fill="#ea580c" radius={[4, 4, 0, 0]} /></BarChart></ResponsiveContainer></div>
          <div className="mt-4"><Table heads={['Department', 'Employees', 'Submitted / expected', 'Submission', 'Late', 'Avg hrs']}>{data.departments.map((d) => (<tr key={d.department}><td className="px-3 py-2 font-medium">{d.department}</td><td className="px-3 py-2">{d.employees}</td>
            <td className="px-3 py-2">{d.submitted} / {d.expected}</td><td className="px-3 py-2">{d.submissionRate}%</td><td className="px-3 py-2">{d.lateRate}%</td><td className="px-3 py-2">{d.avgHours}</td></tr>))}</Table></div></>}</Card></div>)
}
