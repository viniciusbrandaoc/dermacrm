import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarParametroMutation,
  listarParametrosOptions,
  listarParametrosQueryKey,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { ParametroDto } from '@/api/gerado/types.gen';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';

export function PaginaParametros() {
  const consulta = useQuery(listarParametrosOptions());
  return (
    <section className="max-w-3xl">
      <Cabecalho
        titulo="Parâmetros"
        descricao="Configurações da clínica usadas pela agenda e pelo relacionamento."
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum parâmetro">
        {(parametros) => (
          <ul className="divide-y rounded-md border">
            {parametros.map((p) => (
              <LinhaParametro key={p.chave} parametro={p} />
            ))}
          </ul>
        )}
      </ListaComEstados>
    </section>
  );
}

function LinhaParametro({ parametro }: { parametro: ParametroDto }) {
  const [valor, setValor] = useState(parametro.valor ?? '');
  const podeEditar = useSessao((s) => s.pode('PARAMETRO_EDITAR'));
  const queryClient = useQueryClient();
  const salvar = useMutation({
    ...alterarParametroMutation(),
    onSuccess: () => {
      toast.success('Parâmetro salvo');
      void queryClient.invalidateQueries({ queryKey: listarParametrosQueryKey() });
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  const id = `parametro-${parametro.chave}`;
  return (
    <li className="flex flex-wrap items-end gap-3 p-3">
      <div className="min-w-60 flex-1">
        <label htmlFor={id} className="text-sm font-medium">
          {parametro.descricao}
        </label>
        <p className="text-muted-foreground text-xs">
          {parametro.chave} · padrão {parametro.padrao}
        </p>
      </div>
      <Input
        id={id}
        className="w-40"
        value={valor}
        disabled={!podeEditar}
        onChange={(e) => setValor(e.target.value)}
      />
      {podeEditar && (
        <Button
          size="sm"
          variant="outline"
          disabled={salvar.isPending || valor === parametro.valor}
          onClick={() =>
            parametro.chave && salvar.mutate({ path: { chave: parametro.chave }, body: { valor } })
          }
        >
          Salvar
        </Button>
      )}
    </li>
  );
}
