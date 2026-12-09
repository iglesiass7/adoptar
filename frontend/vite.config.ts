import react from '@vitejs/plugin-react'
import { defineConfig, type ProxyOptions } from 'vite'

// En desarrollo, las llamadas a /api y /actuator se redirigen al backend.
// Así el navegador ve un solo origen y no hace falta CORS.
const alBackend: ProxyOptions = {
  target: 'http://localhost:8080',
  // El navegador manda "Origin" en los POST. Si se abre el front como 127.0.0.1 (y no localhost),
  // el backend no lo reconoce como origen permitido y responde 403. Para el backend, el pedido
  // viene del proxy, así que se saca ese encabezado.
  configure: (proxy) => {
    proxy.on('proxyReq', (pedido) => pedido.removeHeader('origin'))
  },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': alBackend,
      '/actuator': alBackend,
    },
  },
})
