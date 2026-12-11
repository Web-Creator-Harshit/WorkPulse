import { useCallback, useEffect, useState } from 'react'; import { errMsg } from '../services/api'
export function useFetch(fn, deps = []) {
  const [data, setData] = useState(null), [loading, setLoading] = useState(true), [error, setError] = useState(null)
  const load = useCallback(() => { setLoading(true); setError(null); return fn().then(setData).catch((e) => setError(errMsg(e))).finally(() => setLoading(false)) }, deps) // eslint-disable-line
  useEffect(() => { load() }, [load])
  return { data, loading, error, reload: load }
}
