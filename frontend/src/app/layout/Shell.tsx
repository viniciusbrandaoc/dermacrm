import { useMutation, useQueryClient } from '@tanstack/react-query';
import { LogOut, Plus } from 'lucide-react';
import { NavLink, Outlet, useNavigate } from 'react-router';
import { sairMutation } from '@/api/gerado/@tanstack/react-query.gen';
import { cn } from '@/lib/utils';
import { nomeDoPerfil } from '@/lib/rotulos';
import { useSessao } from '@/stores/sessao';
import { GRUPOS_DO_MENU, ITENS_DO_MENU } from './menu';

const iniciais = (nome?: string) =>
  (nome ?? '')
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase())
    .join('');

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
    <div className="flex min-h-svh flex-col md:flex-row">
      <a
        href="#conteudo"
        className="focus:bg-background sr-only focus:not-sr-only focus:absolute focus:z-50 focus:p-2"
      >
        Pular para o conteúdo
      </a>
      {/* a coluna roxa ocupa a altura toda da página; o menu fica fixo dentro dela */}
      <div className="bg-sidebar shrink-0 md:w-64">
        <aside className="bg-sidebar text-sidebar-foreground flex flex-col gap-6 p-4 md:sticky md:top-0 md:h-svh md:overflow-y-auto md:py-6">
          <div className="flex items-center gap-2.5 px-2">
            <div
              aria-hidden="true"
              className="bg-sidebar-primary text-sidebar-primary-foreground grid size-9 place-items-center rounded-[10px]"
            >
              <Plus className="size-5" strokeWidth={2.4} />
            </div>
            <div className="min-w-0">
              <p className="text-lg leading-tight font-extrabold text-white">DermaCRM</p>
              {usuario?.clinicaNome && (
                <p className="truncate text-xs text-[#e3d3e9]">{usuario.clinicaNome}</p>
              )}
            </div>
          </div>
          <nav aria-label="Menu principal" className="flex flex-col gap-5">
            {GRUPOS_DO_MENU.map((grupo) => {
              const doGrupo = itens.filter((i) => i.grupo === grupo);
              if (doGrupo.length === 0) return null;
              return (
                <div key={grupo} className="flex flex-col gap-1.5">
                  <p className="mb-1 px-2 text-[11px] font-bold tracking-wider text-[#e3d3e9] uppercase">
                    {grupo}
                  </p>
                  <div className="grid grid-cols-2 gap-1 md:flex md:flex-col">
                    {doGrupo.map(({ para, rotulo, icone: Icone }) => (
                      <NavLink
                        key={para}
                        to={para}
                        end={para === '/'}
                        className={({ isActive }) =>
                          cn(
                            'hover:bg-sidebar-accent flex min-h-11 items-center gap-3 rounded-xl px-3 text-sm font-medium',
                            isActive &&
                              'bg-sidebar-primary text-sidebar-primary-foreground hover:bg-sidebar-primary font-bold',
                          )
                        }
                      >
                        <Icone aria-hidden="true" className="size-5 shrink-0" />
                        {rotulo}
                      </NavLink>
                    ))}
                  </div>
                </div>
              );
            })}
          </nav>
          <div className="bg-sidebar-accent flex items-center gap-2.5 rounded-[14px] p-3 md:mt-auto">
            <div
              aria-hidden="true"
              className="bg-accent text-primary grid size-9 shrink-0 place-items-center rounded-full text-[13px] font-extrabold"
            >
              {iniciais(usuario?.nome)}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-[13px] font-bold text-white">{usuario?.nome}</p>
              <p className="truncate text-xs text-[#e3d3e9]">
                {usuario?.perfis?.map(nomeDoPerfil).join(', ')}
              </p>
            </div>
            <button
              type="button"
              aria-label="Sair"
              onClick={() => sair.mutate({})}
              disabled={sair.isPending}
              className="hover:bg-sidebar grid size-11 shrink-0 place-items-center rounded-[10px] disabled:opacity-50"
            >
              <LogOut aria-hidden="true" className="size-[18px]" />
            </button>
          </div>
        </aside>
      </div>
      <main id="conteudo" className="min-w-0 flex-1 p-4 md:px-10 md:py-7">
        <Outlet />
      </main>
    </div>
  );
}
