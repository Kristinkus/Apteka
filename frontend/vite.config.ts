import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": { target: "http://localhost:8082", changeOrigin: true },
      // Host должен остаться localhost:5173, иначе Spring/Google получат redirect_uri на порт бэкенда
      "/oauth2": { target: "http://localhost:8082", changeOrigin: false },
      "/login/oauth2": { target: "http://localhost:8082", changeOrigin: false },
    },
  },
});
