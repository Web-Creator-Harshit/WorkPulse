import { z } from 'zod'
// Must mirror the backend policy (Dtos.STRONG_PASSWORD): 8-72 chars, upper + lower case letter and a digit.
export const passwordRule = z.string().min(8, 'Must be at least 8 characters').max(72, 'Maximum 72 characters')
  .regex(/[a-z]/, 'Add a lower-case letter').regex(/[A-Z]/, 'Add an upper-case letter').regex(/\d/, 'Add a number')
export const strength = (p = '') => [p.length >= 8, /[a-z]/.test(p) && /[A-Z]/.test(p), /\d/.test(p), /[^A-Za-z0-9]/.test(p)].filter(Boolean).length
