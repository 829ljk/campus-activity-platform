import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: Number(process.env.FRONTEND_PORT || 5173),
    strictPort: true,
    host: '0.0.0.0',
    proxy: { '/api': {
      target: `http://127.0.0.1:${process.env.BACKEND_PORT || 8081}`,
      changeOrigin: true,
      configure(proxy) {
        // The browser talks to Vite on the same origin; do not forward its Origin to Spring.
        proxy.on('proxyReq', request => request.removeHeader('origin'))
      }
    } }
  }
})

