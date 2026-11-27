import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarEvolucaoMutation,
  assinarEvolucaoMutation,
  invalidarEvolucaoMutation,
  registrarEvolucaoMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { EvolucaoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto } from '@/components/Campo';
import { Vazio } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { useSessao } from '@/stores/sessao';
import { CIDS_COMUNS, ehConsulta, formatarDataHora, PADRAO_CID, STATUS_DA_EVOLUCAO } from './prontuario';

const classeTexto =
  'border-input bg-background focus-visible:ring-ring/50 w-full rounded-md border px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]';

type Conteudo = {
  queixa: string;
  exameFisico: string;
  hipoteseCid: string;
  hipoteseDescricao: string;
  conduta: string;
  prescricao: string;
};

const vazio: Conteudo = {
  queixa: '',
  exameFisico: '',
  hipoteseCid: '',
  hipoteseDescricao: '',
  conduta: '',
  prescricao: '',
};

function paraEnvio(c: Conteudo) {
  const t = (s: string) => s.trim() || undefined;
  return {
    queixa: t(c.queixa),
    exameFisico: t(c.exameFisico),
    hipoteseCid: t(c.hipoteseCid.toUpperCase()),
    hipoteseDescricao: t(c.hipoteseDescricao),
    conduta: t(c.conduta),
    prescricao: t(c.prescricao),
  };
}

export function Evolucoes({ pacienteId, evolucoes }: { pacienteId: string; evolucoes: EvolucaoDto[] }) {
  const podeEditar = useSessao((s) => s.pode('PRONTUARIO_EDITAR'));
  const [nova, setNova] = useState(false);
  return (
    <section aria-labelledby="titulo-evolucoes" className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <h2 id="titulo-evolucoes" className="text-lg font-semibold">
          Evoluções
        </h2>
        {podeEditar && !nova && <Button onClick={() => setNova(true)}>Nova evolução</Button>}
      </div>
      {nova && (
        <Card>
          <CardHeader>
            <CardTitle>Nova evolução</CardTitle>
          </CardHeader>
          <CardContent>
            <FormularioEvolucao pacienteId={pacienteId} aoTerminar={() => setNova(false)} />
          </CardContent>
        </Card>
      )}
      {evolucoes.length === 0 && !nova ? (
        <Vazio titulo="Nenhuma evolução registrada" />
      ) : (
        <ol className="space-y-3">
          {evolucoes.map((e) => (
            <li key={e.id}>
              <CartaoEvolucao evolucao={e} />
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

function CartaoEvolucao({ evolucao: e }: { evolucao: EvolucaoDto }) {
  const queryClient = useQueryClient();
  const [editando, setEditando] = useState(false);
  const [invalidando, setInvalidando] = useState(false);
  const [motivo, setMotivo] = useState('');
  const atualizar = () => void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
  const assinar = useMutation({
    ...assinarEvolucaoMutation(),
    onSuccess: () => {
      atualizar();
      toast.success('Evolução assinada');
    },
  });
  const invalidar = useMutation({
    ...invalidarEvolucaoMutation(),
    onSuccess: () => {
      atualizar();
      toast.success('Evolução invalidada; ela continua no histórico');
      setInvalidando(false);
    },
  });
  const status = e.status ?? 'RASCUNHO';
  const invalidada = status === 'INVALIDADA';
  const erro = assinar.error ?? invalidar.error;
  return (
    <Card className={invalidada ? 'opacity-80' : undefined}>
      <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-2">
        <CardTitle className="text-base">
          {formatarDataHora(e.criadoEm)} · {e.profissionalNome}
        </CardTitle>
        <Badge variant={status === 'ASSINADA' ? 'default' : status === 'RASCUNHO' ? 'outline' : 'secondary'}>
          {STATUS_DA_EVOLUCAO[status]}
        </Badge>
      </CardHeader>
      <CardContent className="space-y-3 text-sm">
        {erro && (
          <p role="alert" className="text-destructive">
            {mensagemDeErro(erro)}
          </p>
        )}
        {editando ? (
          <FormularioEvolucao evolucao={e} aoTerminar={() => setEditando(false)} />
        ) : (
          <dl className={invalidada ? 'space-y-2 line-through decoration-1' : 'space-y-2'}>
            <Item rotulo="Queixa" valor={e.queixa} />
            <Item rotulo="Exame físico" valor={e.exameFisico} />
            <Item
              rotulo="Hipótese diagnóstica"
              valor={[e.hipoteseCid, e.hipoteseDescricao].filter(Boolean).join(' · ') || undefined}
            />
            <Item rotulo="Conduta" valor={e.conduta} />
            <Item rotulo="Prescrição" valor={e.prescricao} />
          </dl>
        )}
        {invalidada && (
          <p className="text-muted-foreground">
            Invalidada em {formatarDataHora(e.invalidadaEm)}. Motivo: {e.motivoInvalidacao}
          </p>
        )}
        {status === 'ASSINADA' && (
          <p className="text-muted-foreground text-xs">Assinada em {formatarDataHora(e.assinadaEm)}</p>
        )}
        {e.minha && !invalidada && !editando && (
          <div className="flex flex-wrap gap-2">
            {status === 'RASCUNHO' && (
              <>
                <Button size="sm" variant="outline" onClick={() => setEditando(true)}>
                  Editar rascunho
                </Button>
                <Button
                  size="sm"
                  disabled={assinar.isPending}
                  onClick={() => assinar.mutate({ path: { id: e.id ?? '' } })}
                >
                  Assinar
                </Button>
              </>
            )}
            {!invalidando && (
              <Button size="sm" variant="ghost" onClick={() => setInvalidando(true)}>
                Invalidar
              </Button>
            )}
          </div>
        )}
        {invalidando && (
          <form
            className="space-y-2"
            onSubmit={(ev) => {
              ev.preventDefault();
              if (motivo.trim())
                invalidar.mutate({ path: { id: e.id ?? '' }, body: { motivo: motivo.trim() } });
            }}
          >
            <CampoTexto
              id={`motivo-${e.id}`}
              rotulo="Motivo da invalidação"
              value={motivo}
              maxLength={500}
              onChange={(ev) => setMotivo(ev.target.value)}
            />
            <div className="flex gap-2">
              <Button
                type="submit"
                size="sm"
                variant="destructive"
                disabled={!motivo.trim() || invalidar.isPending}
              >
                Confirmar invalidação
              </Button>
              <Button type="button" size="sm" variant="ghost" onClick={() => setInvalidando(false)}>
                Voltar
              </Button>
            </div>
          </form>
        )}
      </CardContent>
    </Card>
  );
}

function Item({ rotulo, valor }: { rotulo: string; valor?: string }) {
  if (!valor) return null;
  return (
    <div>
      <dt className="text-muted-foreground text-xs font-medium">{rotulo}</dt>
      <dd className="whitespace-pre-line">{valor}</dd>
    </div>
  );
}

function FormularioEvolucao({
  pacienteId,
  evolucao,
  aoTerminar,
}: {
  pacienteId?: string;
  evolucao?: EvolucaoDto;
  aoTerminar: () => void;
}) {
  const queryClient = useQueryClient();
  const [c, setC] = useState<Conteudo>(
    evolucao
      ? {
          queixa: evolucao.queixa ?? '',
          exameFisico: evolucao.exameFisico ?? '',
          hipoteseCid: evolucao.hipoteseCid ?? '',
          hipoteseDescricao: evolucao.hipoteseDescricao ?? '',
          conduta: evolucao.conduta ?? '',
          prescricao: evolucao.prescricao ?? '',
        }
      : vazio,
  );
  const [erroCid, setErroCid] = useState<string | null>(null);
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
      toast.success(evolucao ? 'Rascunho salvo' : 'Evolução registrada como rascunho');
      aoTerminar();
    },
  };
  const criar = useMutation({ ...registrarEvolucaoMutation(), ...opcoes });
  const alterar = useMutation({ ...alterarEvolucaoMutation(), ...opcoes });
  const erro = criar.error ?? alterar.error;
  const muda = (campo: keyof Conteudo) => (v: string) => setC((atual) => ({ ...atual, [campo]: v }));
  const escolherCid = (valor: string) => {
    const conhecido = CIDS_COMUNS.find((x) => x.codigo === valor.toUpperCase());
    setC((atual) => ({
      ...atual,
      hipoteseCid: valor,
      hipoteseDescricao:
        conhecido && !atual.hipoteseDescricao ? conhecido.descricao : atual.hipoteseDescricao,
    }));
  };
  const prefixo = evolucao?.id ?? 'nova';

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={(ev) => {
        ev.preventDefault();
        const cid = c.hipoteseCid.trim().toUpperCase();
        if (cid && !PADRAO_CID.test(cid)) {
          setErroCid('Use o formato do CID 10, como L70 ou L70.0.');
          return;
        }
        setErroCid(null);
        if (evolucao?.id) {
          alterar.mutate({
            path: { id: evolucao.id },
            body: { versao: evolucao.versao ?? 0, ...paraEnvio(c) },
          });
        } else {
          criar.mutate({ path: { pacienteId: pacienteId ?? '' }, body: paraEnvio(c) });
        }
      }}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <AreaDeTexto
        id={`${prefixo}-queixa`}
        rotulo="Queixa e história"
        valor={c.queixa}
        aoMudar={muda('queixa')}
      />
      <AreaDeTexto
        id={`${prefixo}-exame`}
        rotulo="Exame físico dermatológico"
        valor={c.exameFisico}
        aoMudar={muda('exameFisico')}
      />
      <div className="grid gap-3 sm:grid-cols-[10rem_1fr]">
        <CampoTexto
          id={`${prefixo}-cid`}
          rotulo="CID 10"
          list="cids-comuns"
          placeholder="L70.0"
          value={c.hipoteseCid}
          erro={erroCid ?? undefined}
          onChange={(ev) => escolherCid(ev.target.value)}
        />
        <CampoTexto
          id={`${prefixo}-hipotese`}
          rotulo="Hipótese diagnóstica"
          value={c.hipoteseDescricao}
          maxLength={200}
          onChange={(ev) => muda('hipoteseDescricao')(ev.target.value)}
        />
      </div>
      <datalist id="cids-comuns">
        {CIDS_COMUNS.map((x) => (
          <option key={x.codigo} value={x.codigo}>
            {x.descricao}
          </option>
        ))}
      </datalist>
      <AreaDeTexto id={`${prefixo}-conduta`} rotulo="Conduta" valor={c.conduta} aoMudar={muda('conduta')} />
      <AreaDeTexto
        id={`${prefixo}-prescricao`}
        rotulo="Prescrição"
        valor={c.prescricao}
        aoMudar={muda('prescricao')}
      />
      <div className="flex gap-2">
        <Button type="submit" disabled={criar.isPending || alterar.isPending}>
          Salvar rascunho
        </Button>
        <Button type="button" variant="ghost" onClick={aoTerminar}>
          Cancelar
        </Button>
      </div>
      <p className="text-muted-foreground text-xs">
        O rascunho só pode ser editado por você. Depois de assinada, a evolução não muda; um erro se corrige
        invalidando com motivo.
      </p>
    </form>
  );
}

function AreaDeTexto({
  id,
  rotulo,
  valor,
  aoMudar,
}: {
  id: string;
  rotulo: string;
  valor: string;
  aoMudar: (v: string) => void;
}) {
  return (
    <Campo id={id} rotulo={rotulo}>
      <textarea
        id={id}
        rows={3}
        maxLength={8000}
        className={classeTexto}
        value={valor}
        onChange={(e) => aoMudar(e.target.value)}
      />
    </Campo>
  );
}
