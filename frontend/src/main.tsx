import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router/dom';
import { instalarInterceptadores, restaurarSessao } from './api/sessao';
import { Providers } from './app/providers';
import { criarRoteador } from './app/rotas';
import './index.css';

const raiz = document.getElementById('root');
if (!raiz) throw new Error('Elemento #root não encontrado');

instalarInterceptadores();
void restaurarSessao();

createRoot(raiz).render(
  <StrictMode>
    <Providers>
      <RouterProvider router={criarRoteador()} />
    </Providers>
  </StrictMode>,
);
