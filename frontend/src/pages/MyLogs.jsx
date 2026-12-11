import { useState } from 'react'; import { Link } from 'react-router-dom'; import { logsApi } from '../services/api'; import { useFetch } from '../hooks/useFetch'; import { fmtDate, PAGE_SIZE } from '../utils/format'
import { Card, Skeleton, Table, Pagination, Empty, ErrorBox, StatusBadge } from '../components/ui'
export default function MyLogs() {
  const [from, setFrom] = useState(''), [to, setTo] = useState(''), [page, setPage] = useState(1)
  const { data, loading, error, reload } = useFetch(() => logsApi.mine({ from: from || undefined, to: to || undefined, page, size: PAGE_SIZE }), [from, to, page])
  return (
    <div className="space-y-4"><h1 className="text-2xl font-bold">My log history</h1>
      <Card><div className="mb-4 grid max-w-md grid-cols-2 gap-3"><input type="date" aria-label="From" className="inp" value={from} onChange={(e) => { setFrom(e.target.value); setPage(1) }} /><input type="date" aria-label="To" className="inp" value={to} onChange={(e) => { setTo(e.target.value); setPage(1) }} /></div>
        {error && <ErrorBox message={error} onRetry={reload} />}
        {loading ? <Skeleton /> : !data?.items?.length ? <Empty text="No logs found for the selected date range." /> :
          <Table heads={['Date', 'Hours', 'Status', '']}>{data.items.map((l) => (<tr key={l.id}><td className="px-3 py-2">{fmtDate(l.date)}</td><td className="px-3 py-2">{l.totalHours}</td><td className="px-3 py-2"><StatusBadge status={l.status} /></td>
            <td className="px-3 py-2"><Link className="text-brand-600 hover:underline" to={`/logs/${l.id}`}>View</Link></td></tr>))}</Table>}
        <Pagination page={page} total={data?.total || 0} size={PAGE_SIZE} onChange={setPage} /></Card></div>)
}
