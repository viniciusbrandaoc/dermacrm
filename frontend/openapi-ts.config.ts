import { defineConfig } from '@hey-api/openapi-ts';

// O cliente da API é gerado do contrato exportado pelo backend. Nunca edite src/api/gerado.
export default defineConfig({
  input: '../docs/api/openapi.json',
  output: { path: 'src/api/gerado' },
  plugins: [
    { name: '@hey-api/client-axios', runtimeConfigPath: '@/api/configuracao' },
    '@hey-api/typescript',
    '@hey-api/sdk',
    '@tanstack/react-query',
  ],
});
