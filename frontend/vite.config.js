import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The browser only talks to this server; /api is passed on to the Java backend.
// One address for both means the admin cookie works without any cross-site rules.
const proxy = { '/api': process.env.API_URL || 'http://127.0.0.1:8080' };

export default defineConfig({
  plugins: [react()],
  build: { assetsInlineLimit: 0 },
  server: { proxy },
  preview: { proxy },
});
