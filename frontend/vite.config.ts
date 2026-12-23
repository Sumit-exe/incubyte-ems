import { fileURLToPath } from 'node:url'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { loadEnv } from 'vite'
import { defineConfig } from 'vitest/config'

export default defineConfig(({ command, mode }) => {
  const env = loadEnv(mode, process.cwd())
  if (command === 'build' && !env.VITE_API_BASE_URL) {
    throw new Error('Set VITE_API_BASE_URL: it is built into the bundle.')
  }
  return {
    plugins: [react(), tailwindcss()],
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    // The API only accepts this origin, so fail rather than move to another port.
    server: { port: 5180, strictPort: true },
    test: {
      environment: 'jsdom',
      testTimeout: 15_000, // dropdowns and calendars are slow to search without a real browser
      env: { VITE_API_BASE_URL: 'http://api.test/api' },
    },
  }
})
