import { createBrowserRouter } from 'react-router';
import { PaginaInicial } from './PaginaInicial';

export const rotas = createBrowserRouter([{ path: '/', element: <PaginaInicial /> }]);
