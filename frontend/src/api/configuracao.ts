import type { CreateClientConfig } from './gerado/client.gen';

// Mesma origem: o Vite (dev) e o Nginx (contêiner) encaminham /api para o backend.
export const createClientConfig: CreateClientConfig = (config) => ({
  ...config,
  baseURL: '',
  withCredentials: true,
});
