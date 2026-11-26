import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router';
import { Carregando } from '@/components/EstadoDaTela';
import { type Permissao, useSessao } from '@/stores/sessao';

/**
 * Esconde a tela de quem não tem a permissão. Só melhora a experiência: quem decide o acesso é a
 * API, que devolve 403 de qualquer jeito.
 */
export function RotaProtegida({ permissao, children }: { permissao?: Permissao; children: ReactNode }) {
  const estado = useSessao((s) => s.estado);
  const pode = useSessao((s) => s.pode);
  const local = useLocation();
  if (estado === 'verificando') {
    return (
      <div className="p-8">
        <Carregando rotulo="Verificando sua sessão" />
      </div>
    );
  }
  if (estado === 'anonimo') return <Navigate to="/entrar" replace state={{ de: local.pathname }} />;
  if (permissao && !pode(permissao)) {
    return (
      <section className="p-6">
        <h1 className="text-xl font-semibold">Sem permissão</h1>
        <p className="text-muted-foreground mt-2">Seu perfil não tem acesso a esta tela.</p>
      </section>
    );
  }
  return <>{children}</>;
}
