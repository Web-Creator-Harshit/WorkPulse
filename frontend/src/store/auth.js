import { create } from 'zustand'; import { persist } from 'zustand/middleware'
// NOTE: localStorage is simple but XSS-exposed. For stricter security, have backend set an httpOnly cookie instead.
export const useAuth = create(persist((set) => ({
  token: null, user: null,
  login: (token, user) => set({ token, user }),
  setUser: (user) => set({ user }),
  logout: () => set({ token: null, user: null }),
}), { name: 'workpulse-auth' }))
