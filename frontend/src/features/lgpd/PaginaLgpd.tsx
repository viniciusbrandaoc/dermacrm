import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  listarArquivosOrfaosOptions,
  listarArquivosOrfaosQueryKey,
  relatorioDoDpoOptions,
  removerArquivosOrfaosMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import { Abas, type DefinicaoDeAba } from '@/components/Abas';
import { CampoTexto } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatarDataHora } from '@/features/procedimentos/formato';

type AbaLgpd = 'dpo' | 'orfaos';

const ABAS: DefinicaoDeAba<AbaLgpd>[] = [
  { valor: 'dpo', rotulo: 'Acessos ao prontuário (DPO)' },
  { valor: 'orfaos', rotulo: 'Arquivos órfãos' },
];

const ACOES: Record<string, string> = {
  LEITURA: 'Leitura',
  CRIACAO: 'Criação',
  ALTERACAO: 'Alteração',
  EXCLUSAO: 'Exclusão',
  EXPORTACAO: 'Exportação',
};

/** Administração da LGPD: relatório do encarregado (DPO) e limpeza de arquivos órfãos do bucket. */
export function PaginaLgpd() {
  const [aba, setAba] = useState<AbaLgpd>('dpo');
  return (
    <section>
      <Cabecalho
        titulo="LGPD"
        descricao="Relatório do encarregado de dados e conferência dos arquivos clínicos guardados."
      />
      <Abas nome="Seções da LGPD" abas={ABAS} ativa={aba} aoMudar={setAba}>
        {aba === 'dpo' ? <RelatorioDoDpo /> : <ArquivosOrfaos />}
      </Abas>
    </section>
  );
}

function RelatorioDoDpo() {
  const [pacienteId, setPacienteId] = useState('');
  const [de, setDe] = useState('');
  const [ate, setAte] = useState('');
  const filtro = {
    ...(pacienteId.trim() ? { pacienteId: pacienteId.trim() } : {}),
    ...(de ? { de } : {}),
    ...(ate ? { ate } : {}),
  };
  const consulta = useQuery(relatorioDoDpoOptions({ query: filtro }));
  const itens = consulta.data?.itens ?? [];
  return (
    <div>
      <p className="text-muted-foreground mb-3 text-sm">
        Quem acessou o prontuário, quando e de onde. Sem filtro de datas, mostra os últimos 30 dias. Só
        metadados, nunca o conteúdo clínico.
      </p>
      <div className="mb-4 grid gap-3 sm:grid-cols-3">
        <CampoTexto
          id="filtro-paciente"
          rotulo="Código do paciente"
          value={pacienteId}
          onChange={(e) => setPacienteId(e.target.value)}
        />
        <CampoTexto
          id="filtro-de"
          rotulo="De"
          type="date"
          value={de}
          onChange={(e) => setDe(e.target.value)}
        />
        <CampoTexto
          id="filtro-ate"
          rotulo="Até"
          type="date"
          value={ate}
          onChange={(e) => setAte(e.target.value)}
        />
      </div>
      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : itens.length === 0 ? (
        <Vazio titulo="Nenhum acesso no período" />
      ) : (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Quando</TableHead>
              <TableHead>Quem acessou</TableHead>
              <TableHead>Paciente</TableHead>
              <TableHead>Recurso</TableHead>
              <TableHead>Ação</TableHead>
              <TableHead>IP</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {itens.map((a) => (
              <TableRow key={a.id}>
                <TableCell>{formatarDataHora(a.criadoEm)}</TableCell>
                <TableCell>{a.usuarioNome ?? a.usuarioId}</TableCell>
                <TableCell>{a.pacienteNome ?? a.pacienteId ?? ''}</TableCell>
                <TableCell>{a.recurso}</TableCell>
                <TableCell>{a.acao ? ACOES[a.acao] : ''}</TableCell>
                <TableCell>{a.ip}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
    </div>
  );
}

function ArquivosOrfaos() {
  const queryClient = useQueryClient();
  const consulta = useQuery(listarArquivosOrfaosOptions());
  const [selecionadas, setSelecionadas] = useState<string[]>([]);
  const [confirmando, setConfirmando] = useState(false);
  const remover = useMutation({
    ...removerArquivosOrfaosMutation(),
    onSuccess: (r) => {
      toast.success(`${r.removidos ?? 0} arquivo(s) removido(s). A remoção ficou na auditoria.`);
      setSelecionadas([]);
      setConfirmando(false);
      void queryClient.invalidateQueries({ queryKey: listarArquivosOrfaosQueryKey() });
    },
  });
  const alternar = (chave: string) =>
    setSelecionadas((atual) =>
      atual.includes(chave) ? atual.filter((c) => c !== chave) : [...atual, chave],
    );
  return (
    <div>
      <p className="text-muted-foreground mb-3 text-sm">
        Arquivos do bucket sem registro no banco (fotos, miniaturas e laudos), com mais de uma hora. O sistema
        nunca apaga sozinho: confira a lista e remova só o que for lixo.
      </p>
      <div className="mb-3 flex gap-2">
        <Button variant="outline" onClick={() => void consulta.refetch()} disabled={consulta.isFetching}>
          Conferir agora
        </Button>
        <Button
          variant="destructive"
          disabled={selecionadas.length === 0}
          onClick={() => setConfirmando(true)}
        >
          Remover selecionados ({selecionadas.length})
        </Button>
      </div>
      <ListaComEstados consulta={consulta} vazio="Nenhum arquivo órfão encontrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>
                  <span className="sr-only">Selecionar</span>
                </TableHead>
                <TableHead>Arquivo</TableHead>
                <TableHead>Tamanho</TableHead>
                <TableHead>Modificado em</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((o) => (
                <TableRow key={o.chave}>
                  <TableCell>
                    <input
                      type="checkbox"
                      className="size-4"
                      aria-label={`Selecionar ${o.chave}`}
                      checked={selecionadas.includes(o.chave ?? '')}
                      onChange={() => alternar(o.chave ?? '')}
                    />
                  </TableCell>
                  <TableCell className="font-mono text-xs break-all">{o.chave}</TableCell>
                  <TableCell>{((o.tamanhoBytes ?? 0) / 1024).toFixed(1)} KB</TableCell>
                  <TableCell>{formatarDataHora(o.modificadoEm)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>
      <Dialog open={confirmando} onOpenChange={setConfirmando}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Remover arquivos órfãos</DialogTitle>
          </DialogHeader>
          <p className="text-sm">
            Você vai apagar {selecionadas.length} arquivo(s) do bucket. Isso não pode ser desfeito e fica
            registrado na auditoria.
          </p>
          {remover.error && (
            <p role="alert" className="text-destructive text-sm">
              {mensagemDeErro(remover.error)}
            </p>
          )}
          <Button
            variant="destructive"
            disabled={remover.isPending}
            onClick={() => remover.mutate({ body: { chaves: selecionadas, confirmo: true } })}
          >
            Confirmar remoção
          </Button>
        </DialogContent>
      </Dialog>
    </div>
  );
}
