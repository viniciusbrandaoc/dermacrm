import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarLesaoMutation,
  enviarFotoMutation,
  listarFotosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { FotoDto, LesaoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';
import {
  ehConsulta,
  formatarData,
  SITUACOES,
  TIPOS_DE_FOTO,
  VISTAS,
  type Situacao,
  type TipoFoto,
} from './prontuario';

/** URLs assinadas valem 5 minutos: a lista é renovada antes disso. */
const RENOVAR_URLS = 4 * 60_000;
const TAMANHO_MAXIMO = 20 * 1024 * 1024;

function hojeLocal() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export function PainelDaLesao({ lesao, numero }: { lesao: LesaoDto; numero: number }) {
  const podeEditar = useSessao((s) => s.pode('PRONTUARIO_EDITAR'));
  const podeEnviar = useSessao(
    (s) =>
      s.pode('PRONTUARIO_EDITAR') || (s.pode('PROCEDIMENTO_REGISTRAR') && s.pode('PRONTUARIO_LER_LIMITADO')),
  );
  const fotos = useQuery({
    ...listarFotosOptions({ path: { id: lesao.id ?? '' } }),
    staleTime: RENOVAR_URLS,
    refetchInterval: RENOVAR_URLS,
  });
  const [comparar, setComparar] = useState<string[]>([]);
  const lista = fotos.data ?? [];
  const escolhidas = lista.filter((f) => comparar.includes(f.id ?? ''));
  const alternar = (id: string) =>
    setComparar((atual) => (atual.includes(id) ? atual.filter((x) => x !== id) : [...atual, id].slice(-2)));

  return (
    <section aria-labelledby="titulo-lesao" className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h3 id="titulo-lesao" className="text-lg font-semibold">
          Lesão {numero}: {lesao.regiao}
        </h3>
        <div className="flex gap-2">
          <Badge variant="outline">{VISTAS[lesao.vista ?? 'FRENTE']}</Badge>
          <Badge variant={lesao.situacao === 'RESOLVIDA' ? 'secondary' : 'default'}>
            {SITUACOES[lesao.situacao ?? 'EM_ACOMPANHAMENTO']}
          </Badge>
        </div>
      </div>
      {lesao.descricao && <p className="text-sm">{lesao.descricao}</p>}
      {podeEditar && <EditarLesao key={`${lesao.id}-${lesao.versao}`} lesao={lesao} />}

      <div>
        <div className="mb-2 flex flex-wrap items-baseline justify-between gap-2">
          <h4 className="font-medium">Fotos</h4>
          {lista.length >= 2 && (
            <p className="text-muted-foreground text-xs">Marque duas fotos para comparar lado a lado.</p>
          )}
        </div>
        {fotos.isPending ? (
          <Carregando rotulo="Carregando fotos" />
        ) : fotos.isError ? (
          <ErroAoCarregar
            mensagem={mensagemDeErro(fotos.error)}
            aoTentarDeNovo={() => void fotos.refetch()}
          />
        ) : lista.length === 0 ? (
          <Vazio titulo="Nenhuma foto desta lesão" />
        ) : (
          <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3">
            {lista.map((f) => (
              <li key={f.id} className="space-y-1">
                <a href={f.url} target="_blank" rel="noreferrer" className="block">
                  <img
                    src={f.urlMiniatura}
                    alt={`Foto ${TIPOS_DE_FOTO[f.tipo ?? 'CLINICA'].toLowerCase()} de ${formatarData(f.tiradaEm)}`}
                    className="aspect-[4/3] w-full rounded-md border object-cover"
                    loading="lazy"
                  />
                </a>
                <label className="flex items-center gap-2 text-xs">
                  <input
                    type="checkbox"
                    className="size-4"
                    checked={comparar.includes(f.id ?? '')}
                    onChange={() => alternar(f.id ?? '')}
                  />
                  {formatarData(f.tiradaEm)} · {TIPOS_DE_FOTO[f.tipo ?? 'CLINICA']}
                </label>
              </li>
            ))}
          </ul>
        )}
      </div>

      {escolhidas.length === 2 && <Comparacao fotos={escolhidas} />}
      {podeEnviar && <EnviarFoto lesaoId={lesao.id ?? ''} />}
    </section>
  );
}

function Comparacao({ fotos }: { fotos: FotoDto[] }) {
  const [antes, depois] = [...fotos].sort((a, b) => (a.tiradaEm ?? '').localeCompare(b.tiradaEm ?? ''));
  return (
    <figure aria-label="Comparação de fotos" className="rounded-lg border p-3">
      <div className="grid grid-cols-2 gap-3">
        {[antes, depois].map((f, i) => (
          <div key={f?.id}>
            <img
              src={f?.url}
              alt={`${i === 0 ? 'Antes' : 'Depois'}: foto de ${formatarData(f?.tiradaEm)}`}
              className="w-full rounded-md border object-contain"
            />
            <p className="mt-1 text-center text-sm font-medium">
              {i === 0 ? 'Antes' : 'Depois'} · {formatarData(f?.tiradaEm)}
            </p>
          </div>
        ))}
      </div>
      <figcaption className="text-muted-foreground mt-2 text-xs">
        Comparação lado a lado, da mais antiga para a mais recente.
      </figcaption>
    </figure>
  );
}

function EditarLesao({ lesao }: { lesao: LesaoDto }) {
  const queryClient = useQueryClient();
  const [regiao, setRegiao] = useState(lesao.regiao ?? '');
  const [descricao, setDescricao] = useState(lesao.descricao ?? '');
  const [situacao, setSituacao] = useState<Situacao>(lesao.situacao ?? 'EM_ACOMPANHAMENTO');
  const [aberto, setAberto] = useState(false);
  const salvar = useMutation({
    ...alterarLesaoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
      toast.success('Lesão atualizada');
      setAberto(false);
    },
  });
  if (!aberto) {
    return (
      <Button variant="outline" size="sm" onClick={() => setAberto(true)}>
        Editar lesão
      </Button>
    );
  }
  return (
    <form
      className="space-y-3 rounded-md border p-3"
      onSubmit={(e) => {
        e.preventDefault();
        salvar.mutate({
          path: { id: lesao.id ?? '' },
          body: {
            versao: lesao.versao ?? 0,
            regiao: regiao.trim(),
            descricao: descricao.trim() || undefined,
            situacao,
          },
        });
      }}
    >
      {salvar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(salvar.error)}
        </p>
      )}
      <CampoTexto
        id="regiao-edit"
        rotulo="Região"
        value={regiao}
        required
        onChange={(e) => setRegiao(e.target.value)}
      />
      <CampoTexto
        id="descricao-edit"
        rotulo="Descrição"
        value={descricao}
        onChange={(e) => setDescricao(e.target.value)}
      />
      <Campo id="situacao-edit" rotulo="Situação">
        <select
          id="situacao-edit"
          className={classeSelect}
          value={situacao}
          onChange={(e) => setSituacao(e.target.value as Situacao)}
        >
          {Object.entries(SITUACOES).map(([v, r]) => (
            <option key={v} value={v}>
              {r}
            </option>
          ))}
        </select>
      </Campo>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={salvar.isPending || !regiao.trim()}>
          Salvar lesão
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={() => setAberto(false)}>
          Cancelar
        </Button>
      </div>
    </form>
  );
}

function EnviarFoto({ lesaoId }: { lesaoId: string }) {
  const queryClient = useQueryClient();
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [tipo, setTipo] = useState<TipoFoto>('CLINICA');
  const [data, setData] = useState(hojeLocal());
  const [observacao, setObservacao] = useState('');
  const [aviso, setAviso] = useState<string | null>(null);
  const [chave, setChave] = useState(0);
  const enviar = useMutation({
    ...enviarFotoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('listarFotos') });
      void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
      toast.success('Foto enviada sem metadados de localização');
      setArquivo(null);
      setObservacao('');
      setChave((k) => k + 1);
    },
  });
  const aoEnviar = (e: FormEvent) => {
    e.preventDefault();
    setAviso(null);
    if (!arquivo) return setAviso('Escolha uma foto.');
    if (!['image/jpeg', 'image/png'].includes(arquivo.type)) return setAviso('Envie uma foto JPEG ou PNG.');
    if (arquivo.size > TAMANHO_MAXIMO) return setAviso('A foto passa de 20 MB.');
    enviar.mutate({
      path: { id: lesaoId },
      query: { tipo, tiradaEm: data || undefined, observacao: observacao.trim() || undefined },
      body: { arquivo },
    });
  };
  const erro = aviso ?? (enviar.error ? mensagemDeErro(enviar.error) : null);
  return (
    <form className="space-y-3 rounded-md border p-3" onSubmit={aoEnviar} aria-label="Enviar foto">
      <h4 className="font-medium">Enviar foto</h4>
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {erro}
        </p>
      )}
      <Campo id="arquivo-foto" rotulo="Arquivo (JPEG ou PNG, até 20 MB)">
        <Input
          key={chave}
          id="arquivo-foto"
          type="file"
          accept="image/jpeg,image/png"
          onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
        />
      </Campo>
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="tipo-foto" rotulo="Tipo">
          <select
            id="tipo-foto"
            className={classeSelect}
            value={tipo}
            onChange={(e) => setTipo(e.target.value as TipoFoto)}
          >
            {Object.entries(TIPOS_DE_FOTO).map(([v, r]) => (
              <option key={v} value={v}>
                {r}
              </option>
            ))}
          </select>
        </Campo>
        <CampoTexto
          id="data-foto"
          rotulo="Data da foto"
          type="date"
          max={hojeLocal()}
          value={data}
          onChange={(e) => setData(e.target.value)}
        />
      </div>
      <CampoTexto
        id="observacao-foto"
        rotulo="Observação"
        maxLength={500}
        value={observacao}
        onChange={(e) => setObservacao(e.target.value)}
      />
      <Button type="submit" size="sm" disabled={enviar.isPending}>
        {enviar.isPending ? 'Enviando...' : 'Enviar foto'}
      </Button>
    </form>
  );
}
