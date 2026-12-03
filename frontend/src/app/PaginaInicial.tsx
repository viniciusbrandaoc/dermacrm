import { nomeDoPerfil } from '@/lib/rotulos';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { PainelDoInicio } from '@/features/painel/PainelDoInicio';
import { StatusDoSistema } from '@/features/sistema/StatusDoSistema';
import { useSessao } from '@/stores/sessao';

export function PaginaInicial() {
  const usuario = useSessao((s) => s.usuario);
  return (
    <section className="max-w-3xl space-y-4">
      <h1 className="text-2xl font-semibold">Olá, {usuario?.nome?.split(' ')[0]}</h1>
      <PainelDoInicio />
      <Card className="max-w-3xl">
        <CardHeader>
          <CardTitle>
            <h2>{usuario?.clinicaNome}</h2>
          </CardTitle>
          <CardDescription>Você entrou como {usuario?.perfis?.map(nomeDoPerfil).join(', ')}.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          <p>
            Pacientes, agenda e prontuário chegam nas próximas fases. Use o menu para o que o seu perfil já
            permite.
          </p>
          <StatusDoSistema />
        </CardContent>
      </Card>
    </section>
  );
}
