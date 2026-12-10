import { fileURLToPath, URL } from 'node:url'
import { defineConfig, type Plugin } from 'vite'
import vue from '@vitejs/plugin-vue'

function productionCspPlugin(): Plugin {
  const csp = [
    "default-src 'self'",
    "script-src 'self'",
    "style-src 'self' 'unsafe-inline'",
    "img-src 'self' data: https: http:",
    "font-src 'self' data:",
    "connect-src 'self' http://127.0.0.1:8080 http://localhost:8080",
    "object-src 'none'",
    "base-uri 'self'"
  ].join('; ')

  return {
    name: 'minishop-production-csp',
    apply: 'build',
    transformIndexHtml() {
      return [
        {
          tag: 'meta',
          attrs: {
            'http-equiv': 'Content-Security-Policy',
            content: csp
          },
          injectTo: 'head-prepend'
        }
      ]
    }
  }
}

export default defineConfig({
  plugins: [vue(), productionCspPlugin()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  css: {
    preprocessorOptions: {
      scss: {
        api: 'modern-compiler'
      }
    }
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          const normalized = id.replace(/\\/g, '/')
          if (normalized.includes('/node_modules/')) {
            if (normalized.includes('/zrender/')) {
              return 'zrender-vendor'
            }
            if (normalized.includes('/echarts/')) {
              return 'echarts-vendor'
            }
            if (normalized.includes('/tdesign-icons-vue-next/')) {
              return 'tdesign-icons'
            }
            if (
              normalized.includes('/lodash') ||
              normalized.includes('/@popperjs/') ||
              normalized.includes('/dayjs/')
            ) {
              return 'utils-vendor'
            }
            if (
              normalized.includes('/vue/') ||
              normalized.includes('/@vue/') ||
              normalized.includes('/vue-router/') ||
              normalized.includes('/pinia/') ||
              normalized.includes('/axios/')
            ) {
              return 'vue-vendor'
            }
          }
        }
      }
    }
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
