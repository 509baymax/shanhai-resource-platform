import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
const serve = { host: '127.0.0.1', port: 5186, strictPort: true, proxy: { '/api': 'http://127.0.0.1:8096' } }
export default defineConfig({
  plugins: [vue()],
  server: serve,
  preview: serve,
  build: {
    // 本地 Windows 环境重复清空构建目录时进程中断。发布建议在新目录构建。
    emptyOutDir: false,
    chunkSizeWarningLimit: 1100,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('node_modules/echarts') || id.includes('/zrender/')) return 'charts'
          if (id.includes('element-plus/')) return 'ui'
        },
      },
    },
  },
})

