import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  server:{
    proxy:{
      // 화면(5173)에서 /api로 시작하는 요청은 백엔드(8080)로 대신 전달한다
      '/api': 'http://localhost:8080'
    }
  }
})
