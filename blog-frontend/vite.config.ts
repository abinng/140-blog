import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

const server = {
  host: '127.0.0.1',
  port: 5173,
  strictPort: true,
  proxy: { '/api/v1': { target: 'http://127.0.0.1:8080', changeOrigin: true } },
}

export default defineConfig({
  plugins: [vue()],
  server,
  preview: server,
  optimizeDeps: {
    include: ['vue', 'vue-router', 'axios', 'md-editor-v3', 'dompurify', '@giscus/vue'],
  },
})
