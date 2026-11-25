import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// 本通道固定：后端 8085，前端 5175（见 pipeline/RUN_PROMPT.md 通道表）
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': path.resolve(__dirname, 'src') }
  },
  server: {
    host: '0.0.0.0',
    port: 5175,
    strictPort: true,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8085', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8085', changeOrigin: true }
    }
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1600
  },
  // 录屏/交付验看用生产产物预览，同样把 /api 与 /uploads 代理到本通道后端
  preview: {
    host: '0.0.0.0',
    port: 5175,
    strictPort: true,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8085', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8085', changeOrigin: true }
    }
  }
})
