import { useQuery } from '@tanstack/react-query';
import { infoOptions } from '@/api/gerado/@tanstack/react-query.gen';
import { Carregando, ErroAoCarregar } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';

export function StatusDoSistema() {
  const { data, isPending, isError, refetch } = useQuery(infoOptions());
  if (isPending) return <Carregando rotulo="Verificando a API" />;
  if (isError)
    return <ErroAoCarregar mensagem="A API não respondeu." aoTentarDeNovo={() => void refetch()} />;
  return (
    <p className="flex items-center gap-2">
      API {data.nome} <Badge variant="secondary">versão {data.versao}</Badge>
    </p>
  );
}
