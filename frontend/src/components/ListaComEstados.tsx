import type { UseQueryResult } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { mensagemDeErro } from '@/api/erros';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';

/** Aplica os três estados obrigatórios (carregando, erro, vazio) a qualquer lista vinda da API. */
export function ListaComEstados<T>({
  consulta,
  vazio,
  children,
}: {
  consulta: UseQueryResult<T[] | undefined>;
  vazio: string;
  children: (itens: T[]) => ReactNode;
}) {
  if (consulta.isPending) return <Carregando />;
  if (consulta.isError)
    return (
      <ErroAoCarregar
        mensagem={mensagemDeErro(consulta.error)}
        aoTentarDeNovo={() => void consulta.refetch()}
      />
    );
  const itens = consulta.data ?? [];
  if (itens.length === 0) return <Vazio titulo={vazio} />;
  return <>{children(itens)}</>;
}

export function Cabecalho({
  titulo,
  descricao,
  acao,
}: {
  titulo: string;
  descricao?: string;
  acao?: ReactNode;
}) {
  return (
    <div className="mb-4 flex flex-wrap items-end justify-between gap-2">
      <div>
        <h1 className="text-2xl font-semibold">{titulo}</h1>
        {descricao && <p className="text-muted-foreground text-sm">{descricao}</p>}
      </div>
      {acao}
    </div>
  );
}
