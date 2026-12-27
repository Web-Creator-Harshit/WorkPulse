import { create } from 'zustand'; import { persist, createJSONStorage } from 'zustand/middleware'
// The JWT lives in sessionStorage (cleared when the tab/browser closes, never sent anywhere except the Authorization header) and is dropped as soon as it expires.
// Residual risk: any XSS could read it - React escapes all output, there is no raw-HTML rendering, and the build ships a strict Content-Security-Policy. See SECURITY.md.
try { localStorage.removeItem('workpulse-auth') } catch { /* ignore: older versions kept the token in localStorage */ }
const expired = (t) => { try { const p = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); return !p.exp || p.exp * 1000 <= Date.now() } catch { return true } }
export const useAuth = create(persist((set, get) => ({
  token: null, user: null,
  login: (token, user) => set({ token, user }),
  setUser: (user) => set({ user }),
  logout: () => set({ token: null, user: null }),
  isExpired: () => { const t = get().token; return !!t && expired(t) },
}), {
  name: 'workpulse-auth', storage: createJSONStorage(() => sessionStorage), partialize: (s) => ({ token: s.token, user: s.user }),
  onRehydrateStorage: () => (state) => { if (state?.token && expired(state.token)) state.logout() },
}))
