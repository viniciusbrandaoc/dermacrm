import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ClipboardList, LogOut } from 'lucide-react';
import { NavLink, Outlet, useNavigate } from 'react-router';
import { sairMutation } from '@/api/gerado/@tanstack/react-query.gen';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { nomeDoPerfil } from '@/lib/rotulos';
import { useSessao } from '@/stores/sessao';
import { ITENS_DO_MENU } from './menu';

export function Shell() {
  const usuario = useSessao((s) => s.usuario);
  const pode = useSessao((s) => s.pode);
  const encerrar = useSessao((s) => s.sair);
  const navegar = useNavigate();
  const queryClient = useQueryClient();
  const sair = useMutation({
    ...sairMutation(),
    onSettled: () => {
      encerrar();
      queryClient.clear();
      void navegar('/entrar', { replace: true });
    },
  });
  const itens = ITENS_DO_MENU.filter(
    (i) => (!i.permissao || pode(i.permissao)) && (!i.tambem || pode(i.tambem)),
  );

  return (
    <div className="flex min-h-svh">
      <a
        href="#conteudo"
        className="focus:bg-background sr-only focus:not-sr-only focus:absolute focus:z-50 focus:p-2"
      >
        Pular para o conteúdo
      </a>
      <aside className="bg-sidebar text-sidebar-foreground hidden w-60 shrink-0 border-r md:block">
        <div className="flex items-center gap-2 p-4 font-semibold">
          <ClipboardList aria-hidden="true" className="size-5" /> DermaCRM
        </div>
        <nav aria-label="Menu principal" className="space-y-1 px-2">
          {itens.map(({ para, rotulo, icone: Icone }) => (
            <NavLink
              key={para}
              to={para}
              end={para === '/'}
              className={({ isActive }) =>
                cn(
                  'hover:bg-sidebar-accent flex items-center gap-2 rounded-md px-3 py-2 text-sm',
                  isActive && 'bg-sidebar-accent font-medium',
                )
              }
            >
              <Icone aria-hidden="true" className="size-4" />
              {rotulo}
            </NavLink>
          ))}
        </nav>
      </aside>
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between gap-4 border-b px-4 py-3">
          <nav aria-label="Menu compacto" className="flex gap-1 overflow-x-auto md:hidden">
            {itens.map(({ para, rotulo }) => (
              <NavLink
                key={para}
                to={para}
                end={para === '/'}
                className="rounded px-2 py-1 text-sm whitespace-nowrap"
              >
                {rotulo}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto text-right text-sm">
            <p className="font-medium">{usuario?.nome}</p>
            <p className="text-muted-foreground">
              {usuario?.clinicaNome} · {usuario?.perfis?.map(nomeDoPerfil).join(', ')}
            </p>
          </div>
          <Button variant="outline" size="sm" onClick={() => sair.mutate({})} disabled={sair.isPending}>
            <LogOut aria-hidden="true" /> Sair
          </Button>
        </header>
        <main id="conteudo" className="flex-1 p-4 md:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
