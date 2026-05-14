/// <reference types="vite/client" />

/** Типы переменных окружения Vite (префикс VITE_). */
interface ImportMetaEnv {
  readonly VITE_API_URL: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
