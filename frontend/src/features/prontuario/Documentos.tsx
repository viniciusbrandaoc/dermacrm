import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { useFieldArray, useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  baixarAtestadoOptions,
  baixarReceitaOptions,
  emitirAtestadoMutation,
  emitirReceitaMutation,
  enviarLaudoMutation,
  listarAtestadosOptions,
  listarLaudosOptions,
  listarReceitasOptions,
  urlDoLaudoOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { AtestadoDto, LaudoDto, ReceitaDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';
import { ehConsulta, formatarData, formatarDataHora, PADRAO_CID } from './prontuario';

const TAMANHO_MAXIMO_LAUDO = 10 * 1024 * 1024;
const USOS = { TOPICO: 'Uso tópico', ORAL: 'Uso oral' } as const;

type Formulario = 'receita' | 'atestado' | 'laudo' | null;

/** Aba de documentos: dermatologia vê tudo; enfermagem só a lista e o download de laudos. */
export function Documentos({ pacienteId }: { pacienteId: string }) {
  const podeLerTudo = useSessao((s) => s.pode('PRONTUARIO_LER'));
  const podeEmitir = useSessao((s) => s.pode('PRONTUARIO_EDITAR'));
  const [formulario, setFormulario] = useState<Formulario>(null);
  const fechar = () => setFormulario(null);
  return (
    <section aria-labelledby="titulo-documentos" className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 id="titulo-documentos" className="text-lg font-semibold">
          Documentos
        </h2>
        {podeEmitir && !formulario && (
          <div className="flex flex-wrap gap-2">
            <Button onClick={() => setFormulario('receita')}>Emitir receita</Button>
            <Button variant="outline" onClick={() => setFormulario('atestado')}>
              Emitir atestado
            </Button>
            <Button variant="outline" onClick={() => setFormulario('laudo')}>
              Enviar laudo
            </Button>
          </div>
        )}
      </div>
      {formulario === 'receita' && <FormularioReceita pacienteId={pacienteId} aoTerminar={fechar} />}
      {formulario === 'atestado' && <FormularioAtestado pacienteId={pacienteId} aoTerminar={fechar} />}
      {formulario === 'laudo' && <FormularioLaudo pacienteId={pacienteId} aoTerminar={fechar} />}
      {podeLerTudo && <ListaDeReceitas pacienteId={pacienteId} />}
      {podeLerTudo && <ListaDeAtestados pacienteId={pacienteId} />}
      <ListaDeLaudos pacienteId={pacienteId} />
    </section>
  );
}

/** Baixa o PDF gerado pelo servidor sem expor o token em URL: o blob vem pelo cliente gerado. */
function salvarArquivo(blob: Blob, nome: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = nome;
  link.click();
  URL.revokeObjectURL(url);
}

function useBaixarPdf() {
  const queryClient = useQueryClient();
  const [baixando, setBaixando] = useState<string | null>(null);
  const baixar = async (id: string, tipo: 'receita' | 'atestado') => {
    setBaixando(id);
    try {
      const opcoes =
        tipo === 'receita' ? baixarReceitaOptions({ path: { id } }) : baixarAtestadoOptions({ path: { id } });
      const dados = await queryClient.fetchQuery({ ...opcoes, staleTime: 0 });
      salvarArquivo(dados as unknown as Blob, `${tipo}-${id.slice(0, 8)}.pdf`);
    } catch (e) {
      toast.error(mensagemDeErro(e));
    } finally {
      setBaixando(null);
    }
  };
  return { baixando, baixar };
}

function Lista<T>({
  titulo,
  consulta,
  vazio,
  children,
}: {
  titulo: string;
  consulta: { isPending: boolean; isError: boolean; error: unknown; data?: T[]; refetch: () => unknown };
  vazio: string;
  children: (itens: T[]) => React.ReactNode;
}) {
  return (
    <div className="space-y-2">
      <h3 className="font-medium">{titulo}</h3>
      {consulta.isPending ? (
        <Carregando rotulo={`Carregando ${titulo.toLowerCase()}`} />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : consulta.data && consulta.data.length > 0 ? (
        <ul className="space-y-2">{children(consulta.data)}</ul>
      ) : (
        <Vazio titulo={vazio} />
      )}
    </div>
  );
}

function ListaDeReceitas({ pacienteId }: { pacienteId: string }) {
  const consulta = useQuery(listarReceitasOptions({ path: { pacienteId } }));
  const { baixando, baixar } = useBaixarPdf();
  return (
    <Lista titulo="Receitas" consulta={consulta} vazio="Nenhuma receita emitida">
      {(itens: ReceitaDto[]) =>
        itens.map((r) => (
          <li key={r.id} className="flex flex-wrap items-center justify-between gap-2 rounded-md border p-3">
            <div className="text-sm">
              <p className="font-medium">
                {formatarDataHora(r.emitidaEm)} · {r.profissional}
              </p>
              <p className="text-muted-foreground">
                {(r.itens ?? []).map((i) => `${i.medicamento} (${USOS[i.uso]})`).join('; ')}
              </p>
            </div>
            <Button
              variant="outline"
              size="sm"
              disabled={baixando === r.id}
              aria-label={`Baixar PDF da receita de ${formatarDataHora(r.emitidaEm)}`}
              onClick={() => void baixar(r.id ?? '', 'receita')}
            >
              Baixar PDF
            </Button>
          </li>
        ))
      }
    </Lista>
  );
}

function ListaDeAtestados({ pacienteId }: { pacienteId: string }) {
  const consulta = useQuery(listarAtestadosOptions({ path: { pacienteId } }));
  const { baixando, baixar } = useBaixarPdf();
  return (
    <Lista titulo="Atestados" consulta={consulta} vazio="Nenhum atestado emitido">
      {(itens: AtestadoDto[]) =>
        itens.map((a) => (
          <li key={a.id} className="flex flex-wrap items-center justify-between gap-2 rounded-md border p-3">
            <div className="text-sm">
              <p className="font-medium">
                {formatarData(a.data)} · {a.diasAfastamento} {a.diasAfastamento === 1 ? 'dia' : 'dias'} ·{' '}
                {a.profissional}
              </p>
              {a.cid && <Badge variant="outline">CID {a.cid} autorizado</Badge>}
            </div>
            <Button
              variant="outline"
              size="sm"
              disabled={baixando === a.id}
              aria-label={`Baixar PDF do atestado de ${formatarData(a.data)}`}
              onClick={() => void baixar(a.id ?? '', 'atestado')}
            >
              Baixar PDF
            </Button>
          </li>
        ))
      }
    </Lista>
  );
}

function ListaDeLaudos({ pacienteId }: { pacienteId: string }) {
  const queryClient = useQueryClient();
  const consulta = useQuery(listarLaudosOptions({ path: { pacienteId } }));
  const [baixando, setBaixando] = useState<string | null>(null);
  const baixar = async (id: string) => {
    setBaixando(id);
    try {
      // A URL assinada vale 5 minutos: pede uma nova a cada clique e abre na hora.
      const { url } = await queryClient.fetchQuery({ ...urlDoLaudoOptions({ path: { id } }), staleTime: 0 });
      window.open(url, '_blank', 'noopener,noreferrer');
    } catch (e) {
      toast.error(mensagemDeErro(e));
    } finally {
      setBaixando(null);
    }
  };
  return (
    <Lista titulo="Laudos" consulta={consulta} vazio="Nenhum laudo enviado">
      {(itens: LaudoDto[]) =>
        itens.map((l) => (
          <li key={l.id} className="flex flex-wrap items-center justify-between gap-2 rounded-md border p-3">
            <div className="text-sm">
              <p className="font-medium">{l.titulo}</p>
              <p className="text-muted-foreground">
                {formatarDataHora(l.enviadoEm)} · {l.enviadoPor} ·{' '}
                {Math.max(1, Math.round((l.tamanhoBytes ?? 0) / 1024))} KB
              </p>
            </div>
            <Button
              variant="outline"
              size="sm"
              disabled={baixando === l.id}
              aria-label={`Baixar PDF do laudo ${l.titulo}`}
              onClick={() => void baixar(l.id ?? '')}
            >
              Baixar PDF
            </Button>
          </li>
        ))
      }
    </Lista>
  );
}

const esquemaReceita = z.object({
  observacao: z.string().max(500),
  itens: z
    .array(
      z.object({
        medicamento: z.string().trim().min(1, 'Informe o medicamento').max(200),
        posologia: z.string().trim().min(1, 'Informe a posologia').max(500),
        quantidade: z.string().trim().min(1, 'Informe a quantidade').max(60),
        uso: z.enum(['TOPICO', 'ORAL']),
      }),
    )
    .min(1, 'Inclua ao menos um medicamento')
    .max(20),
});
type DadosReceita = z.infer<typeof esquemaReceita>;
const ITEM_VAZIO: DadosReceita['itens'][number] = {
  medicamento: '',
  posologia: '',
  quantidade: '',
  uso: 'TOPICO',
};

function FormularioReceita({ pacienteId, aoTerminar }: { pacienteId: string; aoTerminar: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<DadosReceita>({
    resolver: zodResolver(esquemaReceita),
    defaultValues: { observacao: '', itens: [ITEM_VAZIO] },
  });
  const { fields, append, remove } = useFieldArray({ control: form.control, name: 'itens' });
  const emitir = useMutation({
    ...emitirReceitaMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('listarReceitas') });
      toast.success('Receita emitida');
      aoTerminar();
    },
  });
  const er = form.formState.errors;
  return (
    <Card>
      <CardHeader>
        <CardTitle>Emitir receita</CardTitle>
      </CardHeader>
      <CardContent>
        <form
          noValidate
          className="space-y-4"
          onSubmit={form.handleSubmit((d) =>
            emitir.mutate({
              path: { pacienteId },
              body: { itens: d.itens, observacao: d.observacao.trim() || undefined },
            }),
          )}
        >
          {fields.map((campo, i) => (
            <fieldset key={campo.id} className="grid gap-3 rounded-md border p-3 md:grid-cols-2">
              <legend className="px-1 text-sm font-medium">Medicamento {i + 1}</legend>
              <CampoTexto
                id={`medicamento-${i}`}
                rotulo="Medicamento"
                erro={er.itens?.[i]?.medicamento?.message}
                {...form.register(`itens.${i}.medicamento`)}
              />
              <CampoTexto
                id={`quantidade-${i}`}
                rotulo="Quantidade"
                erro={er.itens?.[i]?.quantidade?.message}
                {...form.register(`itens.${i}.quantidade`)}
              />
              <CampoTexto
                id={`posologia-${i}`}
                rotulo="Posologia"
                className="md:col-span-2"
                erro={er.itens?.[i]?.posologia?.message}
                {...form.register(`itens.${i}.posologia`)}
              />
              <Campo id={`uso-${i}`} rotulo="Via de uso">
                <select id={`uso-${i}`} className={classeSelect} {...form.register(`itens.${i}.uso`)}>
                  <option value="TOPICO">{USOS.TOPICO}</option>
                  <option value="ORAL">{USOS.ORAL}</option>
                </select>
              </Campo>
              {fields.length > 1 && (
                <div className="flex items-end">
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    aria-label={`Remover medicamento ${i + 1}`}
                    onClick={() => remove(i)}
                  >
                    Remover
                  </Button>
                </div>
              )}
            </fieldset>
          ))}
          {er.itens?.root?.message && <p className="text-destructive text-sm">{er.itens.root.message}</p>}
          {fields.length < 20 && (
            <Button type="button" variant="outline" size="sm" onClick={() => append(ITEM_VAZIO)}>
              Adicionar medicamento
            </Button>
          )}
          <CampoTexto
            id="observacao-receita"
            rotulo="Observações (opcional)"
            erro={er.observacao?.message}
            {...form.register('observacao')}
          />
          {emitir.error && (
            <p role="alert" className="text-destructive text-sm">
              {mensagemDeErro(emitir.error)}
            </p>
          )}
          <div className="flex gap-2">
            <Button type="submit" disabled={emitir.isPending}>
              {emitir.isPending ? 'Emitindo' : 'Emitir receita'}
            </Button>
            <Button type="button" variant="ghost" onClick={aoTerminar}>
              Cancelar
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}

const esquemaAtestado = z
  .object({
    diasAfastamento: z.coerce.number().int('Use um número inteiro').min(0).max(365),
    data: z.string().min(1, 'Informe a data'),
    cid: z.string().trim().toUpperCase(),
    cidAutorizado: z.boolean(),
    observacao: z.string().max(500),
  })
  .refine((d) => d.cid === '' || PADRAO_CID.test(d.cid), { path: ['cid'], message: 'Use o formato L70.0' })
  .refine((d) => d.cid === '' || d.cidAutorizado, {
    path: ['cidAutorizado'],
    message: 'O CID só entra no atestado com a autorização do paciente',
  });
type DadosAtestado = z.input<typeof esquemaAtestado>;

function hojeIso() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function FormularioAtestado({ pacienteId, aoTerminar }: { pacienteId: string; aoTerminar: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<DadosAtestado, unknown, z.output<typeof esquemaAtestado>>({
    resolver: zodResolver(esquemaAtestado),
    defaultValues: { diasAfastamento: 1, data: hojeIso(), cid: '', cidAutorizado: false, observacao: '' },
  });
  const emitir = useMutation({
    ...emitirAtestadoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('listarAtestados') });
      toast.success('Atestado emitido');
      aoTerminar();
    },
  });
  const er = form.formState.errors;
  return (
    <Card>
      <CardHeader>
        <CardTitle>Emitir atestado</CardTitle>
      </CardHeader>
      <CardContent>
        <form
          noValidate
          className="grid gap-4 md:grid-cols-2"
          onSubmit={form.handleSubmit((d) =>
            emitir.mutate({
              path: { pacienteId },
              body: {
                diasAfastamento: d.diasAfastamento,
                data: d.data,
                cid: d.cid || undefined,
                cidAutorizado: d.cidAutorizado,
                observacao: d.observacao.trim() || undefined,
              },
            }),
          )}
        >
          <CampoTexto
            id="dias-atestado"
            rotulo="Dias de afastamento"
            type="number"
            min={0}
            max={365}
            erro={er.diasAfastamento?.message}
            {...form.register('diasAfastamento')}
          />
          <CampoTexto
            id="data-atestado"
            rotulo="Data"
            type="date"
            erro={er.data?.message}
            {...form.register('data')}
          />
          <CampoTexto
            id="cid-atestado"
            rotulo="CID (opcional)"
            erro={er.cid?.message}
            {...form.register('cid')}
          />
          <div className="space-y-2">
            <label className="flex items-center gap-2 pt-7 text-sm">
              <input type="checkbox" className="size-4" {...form.register('cidAutorizado')} /> O paciente
              autorizou informar o CID
            </label>
            {er.cidAutorizado?.message && (
              <p className="text-destructive text-sm">{er.cidAutorizado.message}</p>
            )}
          </div>
          <CampoTexto
            id="observacao-atestado"
            rotulo="Observações (opcional)"
            className="md:col-span-2"
            erro={er.observacao?.message}
            {...form.register('observacao')}
          />
          {emitir.error && (
            <p role="alert" className="text-destructive text-sm md:col-span-2">
              {mensagemDeErro(emitir.error)}
            </p>
          )}
          <div className="flex gap-2 md:col-span-2">
            <Button type="submit" disabled={emitir.isPending}>
              {emitir.isPending ? 'Emitindo' : 'Emitir atestado'}
            </Button>
            <Button type="button" variant="ghost" onClick={aoTerminar}>
              Cancelar
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}

function FormularioLaudo({ pacienteId, aoTerminar }: { pacienteId: string; aoTerminar: () => void }) {
  const queryClient = useQueryClient();
  const [titulo, setTitulo] = useState('');
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const enviar = useMutation({
    ...enviarLaudoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('listarLaudos') });
      toast.success('Laudo enviado');
      aoTerminar();
    },
  });
  const aoEnviar = (e: FormEvent) => {
    e.preventDefault();
    setAviso(null);
    if (!titulo.trim()) return setAviso('Informe o título do laudo.');
    if (!arquivo) return setAviso('Escolha um arquivo PDF.');
    if (arquivo.type !== 'application/pdf') return setAviso('Envie um arquivo PDF.');
    if (arquivo.size > TAMANHO_MAXIMO_LAUDO) return setAviso('O laudo passa de 10 MB.');
    enviar.mutate({ path: { pacienteId }, query: { titulo: titulo.trim() }, body: { arquivo } });
  };
  const erro = aviso ?? (enviar.error ? mensagemDeErro(enviar.error) : null);
  return (
    <Card>
      <CardHeader>
        <CardTitle>Enviar laudo</CardTitle>
      </CardHeader>
      <CardContent>
        <form noValidate className="space-y-4" onSubmit={aoEnviar}>
          <CampoTexto
            id="titulo-laudo"
            rotulo="Título"
            value={titulo}
            maxLength={160}
            onChange={(e) => setTitulo(e.target.value)}
          />
          <Campo id="arquivo-laudo" rotulo="Arquivo PDF (até 10 MB)">
            <Input
              id="arquivo-laudo"
              type="file"
              accept="application/pdf"
              onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
            />
          </Campo>
          {erro && (
            <p role="alert" className="text-destructive text-sm">
              {erro}
            </p>
          )}
          <div className="flex gap-2">
            <Button type="submit" disabled={enviar.isPending}>
              {enviar.isPending ? 'Enviando' : 'Enviar laudo'}
            </Button>
            <Button type="button" variant="ghost" onClick={aoTerminar}>
              Cancelar
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}
