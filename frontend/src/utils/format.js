import { format, parseISO } from 'date-fns'
export const fmtDate = (d, f = 'dd MMM yyyy') => (d ? format(typeof d === 'string' ? parseISO(d) : d, f) : '—')
export const todayStr = () => format(new Date(), 'yyyy-MM-dd')
export const PAGE_SIZE = 10
