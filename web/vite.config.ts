/// <reference types="vitest" />
import { defineConfig } from "vite"
import react from "@vitejs/plugin-react"
import { DEFAULT_API_BASE_URL } from "./src/config/api.config"

export default defineConfig({
  plugins: [react()],
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    // Whole-page tests (library page, abacus, world cards) take 1–2 s alone but can pass 5 s when every
    // file runs in parallel on a busy machine; 15 s keeps them from failing on load alone.
    testTimeout: 15000,
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: DEFAULT_API_BASE_URL,
        changeOrigin: true,
        configure: (proxy) => {
          proxy.on("proxyReq", (proxyReq, req) => {
            const authorization = req.headers.authorization
            if (typeof authorization === "string" && authorization.length > 0) {
              proxyReq.setHeader("Authorization", authorization)
            }
          })
        },
      },
    },
  },
})
