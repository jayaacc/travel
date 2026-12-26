import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      // 后端 Spring Boot 服务，可用 VITE_API_TARGET 覆盖
      '/api': {
        target: process.env.VITE_API_TARGET || 'http://localhost:3200',
        changeOrigin: true,
      },
    },
  },
})
