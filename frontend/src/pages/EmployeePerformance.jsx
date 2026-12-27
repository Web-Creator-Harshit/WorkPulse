import { Link, useParams } from 'react-router-dom'; import { ArrowLeft } from 'lucide-react'
import { adminApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { Card, Skeleton, ErrorBox, StatusBadge } from '../components/ui'
const Stat = ({ label, value, tone = '' }) => <div className="rounded-lg bg-slate-50 p-3"><div className={`text-xl font-bold ${tone}`}>{value}</div><div className="text-xs text-slate-500">{label}</div></div>
export default function EmployeePerformance() {
  const { id } = useParams(), { data, loading, error, reload } = useFetch(() => adminApi.performance(id), [id])
  return (
    <div className="mx-auto max-w-3xl space-y-4"><Link to="/admin/employees" className="inline-flex items-center gap-1 text-sm text-brand-600 hover:underline"><ArrowLeft className="h-4 w-4" />Back to employees</Link>
      {error && <ErrorBox message={error} onRetry={reload} />}
      {loading ? <Skeleton rows={4} /> : data && <>
        <div><h1 className="text-2xl font-bold">{data.name}</h1><div className="mt-1 flex items-center gap-2 text-sm text-slate-500">{data.department || 'No department'}<StatusBadge status={data.active ? 'ACTIVE' : 'INACTIVE'} /></div></div>
        {data.windows.map((w) => (<Card key={w.days}><h2 className="mb-1 font-semibold">Last {w.days} days</h2><p className="mb-3 text-xs text-slate-500">{w.workingDays} completed working days (Mon–Fri)</p>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4"><Stat label="On-time" value={`${w.onTimePercent}%`} tone="text-green-600" /><Stat label="Average hours" value={w.avgHours} /><Stat label="Missing days" value={w.missing} tone={w.missing ? 'text-amber-600' : ''} /><Stat label="Late submissions" value={w.late} tone={w.late ? 'text-orange-600' : ''} /></div>
          <div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-200" role="img" aria-label={`${w.submissionPercent}% of working days submitted`}><div className="h-full bg-brand-600" style={{ width: `${Math.min(100, Number(w.submissionPercent))}%` }} /></div>
          <p className="mt-1 text-xs text-slate-500">{w.submitted} of {w.workingDays} days submitted ({w.submissionPercent}%)</p></Card>))}</>}</div>)
}
