import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': process.env.BILLING_API_ORIGIN ?? 'http://localhost:8080',
    },
  },
  preview: {
    proxy: {
      '/api': process.env.BILLING_API_ORIGIN ?? 'http://localhost:8080',
    },
  },
})
