import { useQuery } from '@tanstack/react-query';
import { listarAcessosOptions, listarUsuariosOptions } from '@/api/gerado/@tanstack/react-query.gen';
import { mensagemDeErro } from '@/api/erros';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Cabecalho } from '@/components/ListaComEstados';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';

const ACOES: Record<string, string> = {
  LEITURA: 'Leitura',
  CRIACAO: 'Criação',
  ALTERACAO: 'Alteração',
  EXCLUSAO: 'Exclusão',
  EXPORTACAO: 'Exportação',
};

/** Trilha de acesso a dado clínico dos últimos 30 dias: quem, o quê, quando e de onde. */
export function PaginaAuditoria() {
  const consulta = useQuery(listarAcessosOptions());
  const usuarios = useQuery(listarUsuariosOptions());
  const nome = (id?: string) => usuarios.data?.find((u) => u.id === id)?.nome ?? id;
  const itens = consulta.data?.itens ?? [];
  return (
    <section>
      <Cabecalho
        titulo="Auditoria"
        descricao="Quem acessou dado clínico nos últimos 30 dias. Mostra só metadados, nunca o conteúdo."
      />
      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : itens.length === 0 ? (
        <Vazio titulo="Nenhum acesso a dado clínico no período" />
      ) : (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Quando</TableHead>
              <TableHead>Quem</TableHead>
              <TableHead>Recurso</TableHead>
              <TableHead>Ação</TableHead>
              <TableHead>IP</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {itens.map((a) => (
              <TableRow key={a.id}>
                <TableCell>{a.criadoEm ? new Date(a.criadoEm).toLocaleString('pt-BR') : ''}</TableCell>
                <TableCell>{nome(a.usuarioId)}</TableCell>
                <TableCell>{a.recurso}</TableCell>
                <TableCell>{a.acao ? ACOES[a.acao] : ''}</TableCell>
                <TableCell>{a.ip}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
    </section>
  );
}
