// Remembers which notification ids the admin has already seen (ids are stable per event/day, not sensitive).
const KEY = 'wp-notif-seen'
export const getSeen = () => { try { return new Set(JSON.parse(localStorage.getItem(KEY) || '[]')) } catch { return new Set() } }
export const markSeen = (ids) => { try { localStorage.setItem(KEY, JSON.stringify([...new Set([...getSeen(), ...ids])].slice(-300))) } catch { /* ignore */ } }
