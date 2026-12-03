import { Plus } from 'lucide-react';
import { Link } from 'react-router';
import { nomeDoPerfil } from '@/lib/rotulos';
import { buttonVariants } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { AgendaDeHoje } from '@/features/painel/AgendaDeHoje';
import { PainelDoInicio } from '@/features/painel/PainelDoInicio';
import { StatusDoSistema } from '@/features/sistema/StatusDoSistema';
import { useSessao } from '@/stores/sessao';

function primeiroNome(nome?: string) {
  const partes = (nome ?? '').split(' ').filter(Boolean);
  const titulo = /^(dra?|sra?)\.?$/i.test(partes[0] ?? '');
  return (titulo ? partes.slice(0, 2) : partes.slice(0, 1)).join(' ');
}

function saudacao(hora: number) {
  if (hora < 12) return 'Bom dia';
  if (hora < 18) return 'Boa tarde';
  return 'Boa noite';
}

export function PaginaInicial() {
  const usuario = useSessao((s) => s.usuario);
  const pode = useSessao((s) => s.pode);
  const agora = new Date();
  const data = agora.toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' });
  return (
    <section className="space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div className="space-y-1">
          <p className="text-muted-foreground text-sm first-letter:uppercase">{data}</p>
          <h1>
            {saudacao(agora.getHours())}, {primeiroNome(usuario?.nome)}
          </h1>
        </div>
        {pode('AGENDA_EDITAR') && (
          <Link to="/agenda" className={buttonVariants({ className: 'font-bold' })}>
            <Plus aria-hidden="true" strokeWidth={2.4} /> Novo agendamento
          </Link>
        )}
      </header>
      {pode('AGENDA_LER') && <AgendaDeHoje />}
      <PainelDoInicio />
      <Card>
        <CardHeader>
          <CardTitle>
            <h2>{usuario?.clinicaNome}</h2>
          </CardTitle>
          <CardDescription>Você entrou como {usuario?.perfis?.map(nomeDoPerfil).join(', ')}.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          <p>Use o menu para o que o seu perfil permite.</p>
          <StatusDoSistema />
        </CardContent>
      </Card>
    </section>
  );
}
