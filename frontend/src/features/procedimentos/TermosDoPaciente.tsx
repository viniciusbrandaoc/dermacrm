import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  assinarTermoMutation,
  baixarTermoOptions,
  listarModelosOptions,
  listarTermosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { TermoAssinadoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useBaixarPdf } from '@/lib/baixarPdf';
import { useSessao } from '@/stores/sessao';
import { daOperacao, formatarDataHora } from './formato';

const dosTermos = daOperacao('listarTermos');

const esquema = z.object({
  modeloId: z.string().min(1, 'Escolha o termo'),
  nomeAssinante: z.string().trim().min(3, 'Digite o nome completo de quem assina').max(160),
  aceite: z.boolean().refine((v) => v, 'É preciso aceitar o termo'),
});
type Dados = z.infer<typeof esquema>;

/** Aba "Termos" do paciente: termos assinados e coleta de nova assinatura (nome digitado e aceite). */
export function TermosDoPaciente({ pacienteId }: { pacienteId: string }) {
  // Ler o texto assinado é dado clínico: só quem tem TERMO_LER vê a lista; a recepção só colhe a assinatura.
  const podeLer = useSessao((s) => s.pode('TERMO_LER'));
  const consulta = useQuery({ ...listarTermosOptions({ path: { pacienteId } }), enabled: podeLer });
  const [assinando, setAssinando] = useState(false);
  const [vendo, setVendo] = useState<TermoAssinadoDto | null>(null);
  const { baixando, baixar } = useBaixarPdf();
  return (
    <div>
      <Cabecalho
        titulo="Termos de consentimento"
        descricao="Termos assinados pelo paciente. O texto assinado fica guardado como estava."
        acao={<Button onClick={() => setAssinando(true)}>Colher assinatura</Button>}
      />
      {podeLer ? (
        <ListaComEstados consulta={consulta} vazio="Nenhum termo assinado">
          {(lista) => (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Termo</TableHead>
                  <TableHead>Versão</TableHead>
                  <TableHead>Assinado por</TableHead>
                  <TableHead>Data</TableHead>
                  <TableHead>
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {lista.map((t) => (
                  <TableRow key={t.id}>
                    <TableCell className="font-medium">{t.titulo}</TableCell>
                    <TableCell>v{t.versaoTexto}</TableCell>
                    <TableCell>{t.nomeAssinante}</TableCell>
                    <TableCell>{formatarDataHora(t.assinadoEm)}</TableCell>
                    <TableCell className="space-x-1 text-right">
                      <Button
                        variant="ghost"
                        size="sm"
                        aria-label={`Ver ${t.titulo}`}
                        onClick={() => setVendo(t)}
                      >
                        Ver
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        disabled={baixando === t.id}
                        aria-label={`Baixar PDF de ${t.titulo}`}
                        onClick={() =>
                          void baixar(
                            t.id ?? '',
                            `termo-${(t.id ?? '').slice(0, 8)}.pdf`,
                            baixarTermoOptions({ path: { id: t.id ?? '' } }),
                          )
                        }
                      >
                        Baixar PDF
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </ListaComEstados>
      ) : (
        <p className="text-muted-foreground text-sm">
          Os termos assinados não aparecem para o seu perfil. Use o botão acima para colher uma nova
          assinatura.
        </p>
      )}
      <Dialog open={assinando} onOpenChange={setAssinando}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Colher assinatura</DialogTitle>
          </DialogHeader>
          {assinando && <FormularioAssinatura pacienteId={pacienteId} aoSalvar={() => setAssinando(false)} />}
        </DialogContent>
      </Dialog>
      <Dialog open={vendo !== null} onOpenChange={(aberto) => !aberto && setVendo(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{vendo?.titulo}</DialogTitle>
          </DialogHeader>
          <p className="max-h-72 overflow-y-auto text-sm whitespace-pre-wrap">{vendo?.conteudo}</p>
          <p className="text-muted-foreground text-xs">
            Assinado por {vendo?.nomeAssinante} em {formatarDataHora(vendo?.assinadoEm)}, versão{' '}
            {vendo?.versaoTexto}, IP {vendo?.ip}.
          </p>
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioAssinatura({ pacienteId, aoSalvar }: { pacienteId: string; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const modelos = useQuery(listarModelosOptions());
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: { modeloId: '', nomeAssinante: '', aceite: false },
  });
  const escolhido = useWatch({ control: form.control, name: 'modeloId' });
  const modelo = modelos.data?.find((m) => m.id === escolhido);
  const assinar = useMutation({
    ...assinarTermoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosTermos });
      toast.success('Termo assinado');
      aoSalvar();
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => assinar.mutate({ path: { pacienteId }, body: d }))}
    >
      {assinar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(assinar.error)}
        </p>
      )}
      <Campo id="modeloId" rotulo="Termo" erro={er.modeloId?.message}>
        <select
          id="modeloId"
          className={classeSelect}
          aria-invalid={!!er.modeloId}
          {...form.register('modeloId')}
        >
          <option value="">Escolha</option>
          {modelos.data?.map((m) => (
            <option key={m.id} value={m.id}>
              {m.titulo} (v{m.versaoTexto})
            </option>
          ))}
        </select>
      </Campo>
      {modelo && (
        <p className="bg-secondary text-secondary-foreground max-h-48 overflow-y-auto rounded-md p-3 text-sm whitespace-pre-wrap">
          {modelo.conteudo}
        </p>
      )}
      <CampoTexto
        id="nomeAssinante"
        rotulo="Nome de quem assina (digitado pelo paciente)"
        erro={er.nomeAssinante?.message}
        {...form.register('nomeAssinante')}
      />
      <div>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" className="size-4" {...form.register('aceite')} /> Li e aceito os termos
          acima
        </label>
        {er.aceite && <p className="text-destructive text-sm">{er.aceite.message}</p>}
      </div>
      <Button type="submit" className="w-full" disabled={assinar.isPending}>
        Assinar
      </Button>
    </form>
  );
}
