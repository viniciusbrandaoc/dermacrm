import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle } from 'lucide-react';
import { type KeyboardEvent, useState } from 'react';
import { Link, useParams } from 'react-router';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import { abrirProntuarioOptions, marcarLesaoMutation } from '@/api/gerado/@tanstack/react-query.gen';
import type { LesaoDto } from '@/api/gerado/types.gen';
import { CampoTexto } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useSessao } from '@/stores/sessao';
import { Documentos } from './Documentos';
import { Evolucoes } from './Evolucoes';
import { FormularioAnamnese } from './FormularioAnamnese';
import { MapaCorporal } from './MapaCorporal';
import { PainelDaLesao } from './PainelDaLesao';
import { ehConsulta, formatarData, regiaoSugerida, SITUACOES, VISTAS, type Vista } from './prontuario';

type Aba = 'mapa' | 'evolucoes' | 'anamnese' | 'documentos';
const ROTULOS: Record<Aba, string> = {
  mapa: 'Mapa e fotos',
  evolucoes: 'Evoluções',
  anamnese: 'Anamnese',
  documentos: 'Documentos',
};
const SEXOS: Record<string, string> = { FEMININO: 'Feminino', MASCULINO: 'Masculino', OUTRO: 'Outro' };

export function PaginaProntuario() {
  const { id = '' } = useParams();
  const podeEditar = useSessao((s) => s.pode('PRONTUARIO_EDITAR'));
  const consulta = useQuery(abrirProntuarioOptions({ path: { pacienteId: id } }));
  const [aba, setAba] = useState<Aba>('mapa');
  const [selecionadaId, setSelecionadaId] = useState<string | undefined>();
  const [marcando, setMarcando] = useState<{ vista: Vista; x: number; y: number } | null>(null);

  if (consulta.isPending) return <Carregando rotulo="Abrindo prontuário" />;
  if (consulta.isError) {
    return (
      <ErroAoCarregar
        mensagem={mensagemDeErro(consulta.error)}
        aoTentarDeNovo={() => void consulta.refetch()}
      />
    );
  }
  const p = consulta.data;
  const paciente = p.paciente;
  const lesoes = p.lesoes ?? [];
  const selecionada = lesoes.find((l) => l.id === selecionadaId) ?? lesoes[0];
  const abas: Aba[] = p.limitado ? ['mapa', 'documentos'] : ['mapa', 'evolucoes', 'anamnese', 'documentos'];
  const aoTeclar = (e: KeyboardEvent<HTMLButtonElement>) => {
    const i = abas.indexOf(aba);
    const proxima =
      e.key === 'ArrowRight'
        ? abas[(i + 1) % abas.length]
        : e.key === 'ArrowLeft'
          ? abas[(i - 1 + abas.length) % abas.length]
          : undefined;
    if (proxima) {
      e.preventDefault();
      setAba(proxima);
      document.getElementById(`aba-${proxima}`)?.focus();
    }
  };

  return (
    <section className="space-y-5">
      <header className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-muted-foreground text-sm">Prontuário</p>
          <h1 className="text-2xl font-semibold">{paciente?.nome}</h1>
          <p className="text-muted-foreground text-sm">
            {[
              paciente?.idade !== undefined ? `${paciente.idade} anos` : null,
              paciente?.sexo ? SEXOS[paciente.sexo] : null,
              paciente?.convenio,
            ]
              .filter(Boolean)
              .join(' · ')}
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Badge variant="outline">Fototipo {paciente?.fototipo ?? 'não informado'}</Badge>
          <Button variant="outline" size="sm" asChild>
            <Link to={`/pacientes/${id}`}>Cadastro</Link>
          </Button>
        </div>
      </header>

      {paciente?.alergias ? (
        <Alert variant="destructive">
          <AlertTriangle aria-hidden="true" />
          <AlertTitle>Alergias</AlertTitle>
          <AlertDescription>{paciente.alergias}</AlertDescription>
        </Alert>
      ) : (
        <p className="text-muted-foreground text-sm">Nenhuma alergia informada no cadastro.</p>
      )}
      {p.limitado && (
        <p className="bg-muted rounded-md px-3 py-2 text-sm">
          Leitura limitada: anamnese e evoluções são visíveis só para dermatologistas.
        </p>
      )}

      <div role="tablist" aria-label="Seções do prontuário" className="flex gap-1 border-b">
        {abas.map((a) => (
          <button
            key={a}
            id={`aba-${a}`}
            type="button"
            role="tab"
            aria-selected={aba === a}
            aria-controls={`painel-${a}`}
            tabIndex={aba === a ? 0 : -1}
            onClick={() => setAba(a)}
            onKeyDown={aoTeclar}
            className={
              aba === a
                ? 'border-primary -mb-px border-b-2 px-3 py-2 text-sm font-medium'
                : 'text-muted-foreground hover:text-foreground px-3 py-2 text-sm'
            }
          >
            {ROTULOS[a]}
            {a === 'evolucoes' && p.evolucoes ? ` (${p.evolucoes.length})` : ''}
            {a === 'mapa' ? ` (${lesoes.length})` : ''}
          </button>
        ))}
      </div>

      <div role="tabpanel" id={`painel-${aba}`} aria-labelledby={`aba-${aba}`}>
        {aba === 'mapa' && (
          <div className="grid gap-6 lg:grid-cols-[minmax(0,22rem)_1fr]">
            <div className="space-y-3">
              <MapaCorporal
                lesoes={lesoes}
                selecionada={selecionada?.id}
                aoSelecionar={(l) => setSelecionadaId(l.id)}
                aoMarcar={podeEditar ? (vista, x, y) => setMarcando({ vista, x, y }) : undefined}
              />
              {podeEditar && (
                <p className="text-muted-foreground text-xs">Clique na figura para marcar uma lesão nova.</p>
              )}
              <ListaDeLesoes lesoes={lesoes} selecionada={selecionada?.id} aoSelecionar={setSelecionadaId} />
            </div>
            <div>
              {selecionada ? (
                <PainelDaLesao
                  key={selecionada.id}
                  lesao={selecionada}
                  numero={lesoes.indexOf(selecionada) + 1}
                />
              ) : (
                <Vazio titulo="Nenhuma lesão marcada">
                  {podeEditar && <p className="text-sm">Clique no mapa corporal para marcar a primeira.</p>}
                </Vazio>
              )}
            </div>
          </div>
        )}
        {aba === 'documentos' && <Documentos pacienteId={id} />}
        {aba === 'evolucoes' && <Evolucoes pacienteId={id} evolucoes={p.evolucoes ?? []} />}
        {aba === 'anamnese' && (
          <FormularioAnamnese
            key={p.versaoAnamnese ?? 'nova'}
            pacienteId={id}
            paciente={paciente}
            anamnese={p.anamnese}
            versao={p.versaoAnamnese}
          />
        )}
      </div>

      <Dialog open={marcando !== null} onOpenChange={(aberto) => !aberto && setMarcando(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Marcar lesão</DialogTitle>
            <DialogDescription>
              {marcando ? `${VISTAS[marcando.vista]}, na posição clicada do mapa.` : ''}
            </DialogDescription>
          </DialogHeader>
          {marcando && (
            <NovaLesao
              pacienteId={id}
              {...marcando}
              aoSalvar={(l) => {
                setMarcando(null);
                setSelecionadaId(l.id);
              }}
            />
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}

function ListaDeLesoes({
  lesoes,
  selecionada,
  aoSelecionar,
}: {
  lesoes: LesaoDto[];
  selecionada?: string;
  aoSelecionar: (id?: string) => void;
}) {
  if (lesoes.length === 0) return null;
  return (
    <ol aria-label="Lesões marcadas" className="space-y-1 text-sm">
      {lesoes.map((l, i) => (
        <li key={l.id}>
          <button
            type="button"
            aria-current={l.id === selecionada ? 'true' : undefined}
            onClick={() => aoSelecionar(l.id)}
            className={
              l.id === selecionada
                ? 'bg-accent w-full rounded-md px-2 py-1 text-left font-medium'
                : 'hover:bg-accent w-full rounded-md px-2 py-1 text-left'
            }
          >
            {i + 1}. {l.regiao} · {SITUACOES[l.situacao ?? 'EM_ACOMPANHAMENTO']} · {l.quantidadeDeFotos ?? 0}{' '}
            {l.quantidadeDeFotos === 1 ? 'foto' : 'fotos'}
            {l.ultimaFoto ? ` (última em ${formatarData(l.ultimaFoto)})` : ''}
          </button>
        </li>
      ))}
    </ol>
  );
}

function NovaLesao({
  pacienteId,
  vista,
  x,
  y,
  aoSalvar,
}: {
  pacienteId: string;
  vista: Vista;
  x: number;
  y: number;
  aoSalvar: (l: LesaoDto) => void;
}) {
  const queryClient = useQueryClient();
  const [regiao, setRegiao] = useState(regiaoSugerida(vista, x, y));
  const [descricao, setDescricao] = useState('');
  const marcar = useMutation({
    ...marcarLesaoMutation(),
    onSuccess: (l) => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
      toast.success('Lesão marcada');
      aoSalvar(l);
    },
  });
  return (
    <form
      className="space-y-3"
      onSubmit={(e) => {
        e.preventDefault();
        marcar.mutate({
          path: { pacienteId },
          body: { vista, x, y, regiao: regiao.trim(), descricao: descricao.trim() || undefined },
        });
      }}
    >
      {marcar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(marcar.error)}
        </p>
      )}
      <CampoTexto
        id="nova-regiao"
        rotulo="Região"
        required
        maxLength={80}
        value={regiao}
        onChange={(e) => setRegiao(e.target.value)}
      />
      <CampoTexto
        id="nova-descricao"
        rotulo="Descrição"
        maxLength={1000}
        placeholder="Ex.: nevo pigmentado de 4 mm"
        value={descricao}
        onChange={(e) => setDescricao(e.target.value)}
      />
      <Button type="submit" className="w-full" disabled={!regiao.trim() || marcar.isPending}>
        Marcar lesão
      </Button>
    </form>
  );
}
