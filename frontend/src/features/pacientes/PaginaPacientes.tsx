import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Search, UserPlus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro } from '@/api/erros';
import { buscarPacientesOptions } from '@/api/gerado/@tanstack/react-query.gen';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Cabecalho } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';

const TAMANHO = 15;

/** Espera o usuário parar de digitar antes de buscar. */
function useAtrasado<T>(valor: T, ms = 300) {
  const [atrasado, setAtrasado] = useState(valor);
  useEffect(() => {
    const t = setTimeout(() => setAtrasado(valor), ms);
    return () => clearTimeout(t);
  }, [valor, ms]);
  return atrasado;
}

export function PaginaPacientes() {
  const [busca, setBusca] = useState('');
  const [pagina, setPagina] = useState(0);
  const [inativos, setInativos] = useState(false);
  const termo = useAtrasado(busca.trim());
  const podeEditar = useSessao((s) => s.pode('PACIENTE_EDITAR'));
  const navegar = useNavigate();
  const consulta = useQuery({
    ...buscarPacientesOptions({
      query: { busca: termo || undefined, incluirInativos: inativos, pagina, tamanho: TAMANHO },
    }),
    placeholderData: keepPreviousData,
  });
  const total = consulta.data?.total ?? 0;
  const ultimaPagina = Math.max(0, Math.ceil(total / TAMANHO) - 1);

  return (
    <section>
      <Cabecalho
        titulo="Pacientes"
        descricao="Busque por nome, CPF ou telefone."
        acao={
          podeEditar && (
            <Button asChild>
              <Link to="/pacientes/novo">
                <UserPlus aria-hidden="true" /> Novo paciente
              </Link>
            </Button>
          )
        }
      />
      <div className="mb-4 flex flex-wrap items-end gap-4">
        <div className="min-w-64 flex-1 space-y-2">
          <Label htmlFor="busca">Buscar paciente</Label>
          <div className="relative">
            <Search aria-hidden="true" className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
            <Input
              id="busca"
              type="search"
              className="pl-8"
              placeholder="Nome, CPF ou telefone"
              value={busca}
              onChange={(e) => {
                setBusca(e.target.value);
                setPagina(0);
              }}
            />
          </div>
        </div>
        <label className="flex items-center gap-2 pb-2 text-sm">
          <input
            type="checkbox"
            className="size-4"
            checked={inativos}
            onChange={(e) => {
              setInativos(e.target.checked);
              setPagina(0);
            }}
          />
          Mostrar inativos
        </label>
      </div>

      {consulta.isPending ? (
        <Carregando rotulo="Carregando pacientes" />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : (consulta.data.itens ?? []).length === 0 ? (
        <Vazio titulo={termo ? `Nenhum paciente encontrado para “${termo}”` : 'Nenhum paciente cadastrado'}>
          {podeEditar && (
            <Button asChild variant="outline" size="sm">
              <Link to="/pacientes/novo">Cadastrar paciente</Link>
            </Button>
          )}
        </Vazio>
      ) : (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Idade</TableHead>
                <TableHead>CPF</TableHead>
                <TableHead>Telefone</TableHead>
                <TableHead>Convênio</TableHead>
                <TableHead>Situação</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {consulta.data.itens?.map((p) => (
                <TableRow
                  key={p.id}
                  className="hover:bg-muted/50 cursor-pointer"
                  onClick={() => void navegar(`/pacientes/${p.id}`)}
                >
                  <TableCell className="font-medium">
                    <Link
                      to={`/pacientes/${p.id}`}
                      className="underline-offset-4 hover:underline"
                      onClick={(e) => e.stopPropagation()}
                    >
                      {p.nomeSocial ?? p.nome}
                    </Link>
                    {p.nomeSocial && <span className="text-muted-foreground block text-xs">{p.nome}</span>}
                  </TableCell>
                  <TableCell>{p.idade} anos</TableCell>
                  <TableCell className="tabular-nums">{p.cpfMascarado ?? 'não informado'}</TableCell>
                  <TableCell className="tabular-nums">{p.telefone}</TableCell>
                  <TableCell>{p.convenio ?? 'Particular'}</TableCell>
                  <TableCell>
                    {p.ativo ? <Badge>Ativo</Badge> : <Badge variant="secondary">Inativo</Badge>}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <nav aria-label="Paginação" className="mt-4 flex items-center justify-between text-sm">
            <p aria-live="polite">
              {total} paciente{total === 1 ? '' : 's'} · página {pagina + 1} de {ultimaPagina + 1}
            </p>
            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={pagina === 0}
                onClick={() => setPagina((p) => p - 1)}
              >
                Anterior
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={pagina >= ultimaPagina}
                onClick={() => setPagina((p) => p + 1)}
              >
                Próxima
              </Button>
            </div>
          </nav>
        </>
      )}
    </section>
  );
}
