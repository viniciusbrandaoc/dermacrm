import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import { listarLeadsOptions, mudarStatusDoLeadMutation } from '@/api/gerado/@tanstack/react-query.gen';
import type { LeadDto } from '@/api/gerado/types.gen';
import { Campo, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useSessao } from '@/stores/sessao';
import { ConfirmarExclusao, FormularioConversao, FormularioLead, FormularioPerda } from './DialogosDoLead';
import {
  destinosPossiveis,
  ehConsultaDeLeads,
  ETAPAS,
  ORIGENS,
  ROTULO_DA_ETAPA,
  type StatusDoLead,
} from './leads';

type Dialogo =
  { tipo: 'novo' } | { tipo: 'editar' | 'perda' | 'conversao' | 'exclusao'; lead: LeadDto } | null;

const TITULO: Record<'novo' | 'editar' | 'perda' | 'conversao' | 'exclusao', string> = {
  novo: 'Novo lead',
  editar: 'Editar lead',
  perda: 'Lead perdido',
  conversao: 'Converter em paciente',
  exclusao: 'Excluir lead',
};

/** Funil de leads em colunas por etapa, com filtro por etapa, mudança de etapa, conversão e exclusão. */
export function PaginaLeads() {
  const podeEditar = useSessao((s) => s.pode('LEAD_EDITAR'));
  const podeConverter = useSessao((s) => s.pode('PACIENTE_EDITAR'));
  const [filtro, setFiltro] = useState<StatusDoLead | ''>('');
  const consulta = useQuery(listarLeadsOptions());
  const [dialogo, setDialogo] = useState<Dialogo>(null);
  const fechar = () => setDialogo(null);
  const etapas = filtro ? ETAPAS.filter((e) => e === filtro) : ETAPAS;

  return (
    <section>
      <Cabecalho
        titulo="Leads"
        descricao="Quem ainda não é paciente: acompanhe cada contato até virar paciente ou ser perdido."
        acao={podeEditar && <Button onClick={() => setDialogo({ tipo: 'novo' })}>Novo lead</Button>}
      />
      <Campo id="filtro-etapa" rotulo="Mostrar etapa" className="mb-4 max-w-xs">
        <select
          id="filtro-etapa"
          className={classeSelect}
          value={filtro}
          onChange={(e) => setFiltro(e.target.value as StatusDoLead | '')}
        >
          <option value="">Todas as etapas</option>
          {ETAPAS.map((e) => (
            <option key={e} value={e}>
              {ROTULO_DA_ETAPA[e]}
            </option>
          ))}
        </select>
      </Campo>
      <ListaComEstados consulta={consulta} vazio="Nenhum lead cadastrado">
        {(leads) => (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
            {etapas.map((etapa) => {
              const daEtapa = leads.filter((l) => l.status === etapa);
              return (
                <section
                  key={etapa}
                  aria-labelledby={`coluna-${etapa}`}
                  className="bg-muted/40 rounded-md border p-3"
                >
                  <h2
                    id={`coluna-${etapa}`}
                    className="mb-3 flex items-center justify-between text-sm font-semibold"
                  >
                    {ROTULO_DA_ETAPA[etapa]}
                    <Badge variant="secondary">{daEtapa.length}</Badge>
                  </h2>
                  {daEtapa.length === 0 ? (
                    <p className="text-muted-foreground text-sm">Nenhum lead nesta etapa.</p>
                  ) : (
                    <ul className="space-y-3">
                      {daEtapa.map((l) => (
                        <CartaoDoLead
                          key={l.id}
                          lead={l}
                          podeEditar={podeEditar}
                          podeConverter={podeConverter}
                          abrir={setDialogo}
                        />
                      ))}
                    </ul>
                  )}
                </section>
              );
            })}
          </div>
        )}
      </ListaComEstados>
      <Dialog open={dialogo !== null} onOpenChange={(aberto) => !aberto && fechar()}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{dialogo ? TITULO[dialogo.tipo] : ''}</DialogTitle>
          </DialogHeader>
          {dialogo?.tipo === 'novo' && <FormularioLead aoSalvar={fechar} />}
          {dialogo?.tipo === 'editar' && <FormularioLead lead={dialogo.lead} aoSalvar={fechar} />}
          {dialogo?.tipo === 'perda' && <FormularioPerda lead={dialogo.lead} aoConcluir={fechar} />}
          {dialogo?.tipo === 'conversao' && <FormularioConversao lead={dialogo.lead} aoConcluir={fechar} />}
          {dialogo?.tipo === 'exclusao' && <ConfirmarExclusao lead={dialogo.lead} aoConcluir={fechar} />}
        </DialogContent>
      </Dialog>
    </section>
  );
}

function CartaoDoLead({
  lead,
  podeEditar,
  podeConverter,
  abrir,
}: {
  lead: LeadDto;
  podeEditar: boolean;
  podeConverter: boolean;
  abrir: (d: Dialogo) => void;
}) {
  const queryClient = useQueryClient();
  const mudar = useMutation({
    ...mudarStatusDoLeadMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsultaDeLeads });
      toast.success('Etapa atualizada');
    },
  });
  const status = lead.status ?? 'NOVO';
  const destinos = destinosPossiveis(status);
  const aoMover = (novo: string) => {
    if (novo === 'PERDIDO') abrir({ tipo: 'perda', lead });
    else if (novo) mudar.mutate({ path: { id: lead.id ?? '' }, body: { status: novo as StatusDoLead } });
  };
  return (
    <li className="bg-card space-y-2 rounded-md border p-3 text-sm">
      <p className="font-medium">{lead.nome}</p>
      <p className="text-muted-foreground">
        {lead.telefone}
        {lead.email && <> · {lead.email}</>}
      </p>
      <p className="text-muted-foreground">
        Origem: {lead.origem ? ORIGENS[lead.origem] : ''}
        {lead.interesse && <> · Interesse: {lead.interesse}</>}
      </p>
      {lead.motivoPerda && <p className="text-muted-foreground">Motivo: {lead.motivoPerda}</p>}
      {lead.pacienteId && <p className="text-muted-foreground">Virou paciente.</p>}
      {mudar.error && (
        <p role="alert" className="text-destructive">
          {mensagemDeErro(mudar.error)}
        </p>
      )}
      {podeEditar && (
        <div className="flex flex-wrap items-center gap-2">
          {destinos.length > 0 && (
            <>
              <label htmlFor={`mover-${lead.id}`} className="sr-only">
                Mover {lead.nome} para
              </label>
              <select
                id={`mover-${lead.id}`}
                className={classeSelect + ' max-w-44'}
                value=""
                disabled={mudar.isPending}
                onChange={(e) => aoMover(e.target.value)}
              >
                <option value="">Mover para...</option>
                {destinos.map((d) => (
                  <option key={d} value={d}>
                    {ROTULO_DA_ETAPA[d]}
                  </option>
                ))}
              </select>
            </>
          )}
          {podeConverter && status !== 'CONVERTIDO' && status !== 'PERDIDO' && (
            <Button
              size="sm"
              aria-label={`Converter ${lead.nome} em paciente`}
              onClick={() => abrir({ tipo: 'conversao', lead })}
            >
              Converter
            </Button>
          )}
          <Button
            size="sm"
            variant="outline"
            aria-label={`Editar ${lead.nome}`}
            onClick={() => abrir({ tipo: 'editar', lead })}
          >
            Editar
          </Button>
          {status !== 'CONVERTIDO' && (
            <Button
              size="sm"
              variant="ghost"
              aria-label={`Excluir ${lead.nome}`}
              onClick={() => abrir({ tipo: 'exclusao', lead })}
            >
              Excluir
            </Button>
          )}
        </div>
      )}
    </li>
  );
}
