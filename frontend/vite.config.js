import { defineConfig, loadEnv } from 'vite'; import react from '@vitejs/plugin-react'
// Production builds get a strict Content-Security-Policy (dev server keeps Vite's inline HMR scripts working).
const csp = (api) => ["default-src 'self'", "script-src 'self'", "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com", "font-src 'self' https://fonts.gstatic.com", "img-src 'self' data:", `connect-src 'self' ${api}`, "object-src 'none'", "base-uri 'self'", "form-action 'self'"].join('; ')
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), ''), api = (() => { try { return new URL(env.VITE_API_BASE_URL || 'http://localhost:8000/api').origin } catch { return '' } })()
  return { plugins: [react(), { name: 'workpulse-csp', apply: 'build', transformIndexHtml: (html) => html.replace('</head>', `<meta http-equiv="Content-Security-Policy" content="${csp(api)}"/><meta name="referrer" content="no-referrer"/></head>`) }] }
})
