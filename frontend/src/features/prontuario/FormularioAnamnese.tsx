import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import { salvarAnamneseMutation } from '@/api/gerado/@tanstack/react-query.gen';
import type { AnamneseDto, PacienteDoProntuarioDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto } from '@/components/Campo';
import { Button } from '@/components/ui/button';
import { useSessao } from '@/stores/sessao';
import { ehConsulta } from './prontuario';

type Textos = Omit<
  AnamneseDto,
  'usaFotoprotetor' | 'historicoFamiliarCancerPele' | 'historicoPessoalCancerPele'
>;

const CAMPOS_DE_TEXTO: { campo: keyof Textos; rotulo: string; longo?: boolean }[] = [
  { campo: 'queixaPrincipal', rotulo: 'Queixa principal', longo: true },
  { campo: 'exposicaoSolar', rotulo: 'Exposição solar' },
  { campo: 'medicamentosEmUso', rotulo: 'Medicamentos em uso', longo: true },
  { campo: 'comorbidades', rotulo: 'Comorbidades' },
  { campo: 'cirurgiasPrevias', rotulo: 'Cirurgias prévias' },
  { campo: 'tratamentosAnteriores', rotulo: 'Tratamentos dermatológicos anteriores', longo: true },
  { campo: 'habitos', rotulo: 'Hábitos (fumo, álcool, rotina de cuidados)' },
  { campo: 'observacoes', rotulo: 'Observações', longo: true },
];

const PERGUNTAS: {
  campo: 'usaFotoprotetor' | 'historicoFamiliarCancerPele' | 'historicoPessoalCancerPele';
  rotulo: string;
}[] = [
  { campo: 'usaFotoprotetor', rotulo: 'Usa fotoprotetor todos os dias' },
  { campo: 'historicoFamiliarCancerPele', rotulo: 'Histórico familiar de câncer de pele' },
  { campo: 'historicoPessoalCancerPele', rotulo: 'Histórico pessoal de câncer de pele' },
];

/** Fototipo e alergias vêm do cadastro do paciente; aqui ficam só os dados da anamnese. */
export function FormularioAnamnese({
  pacienteId,
  paciente,
  anamnese,
  versao,
}: {
  pacienteId: string;
  paciente?: PacienteDoProntuarioDto;
  anamnese?: AnamneseDto;
  versao?: number;
}) {
  const queryClient = useQueryClient();
  const podeEditar = useSessao((s) => s.pode('PRONTUARIO_EDITAR'));
  const [dados, setDados] = useState<AnamneseDto>(anamnese ?? {});
  const salvar = useMutation({
    ...salvarAnamneseMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsulta('abrirProntuario') });
      toast.success('Anamnese salva');
    },
  });
  const mudou = JSON.stringify(dados) !== JSON.stringify(anamnese ?? {});
  return (
    <section aria-labelledby="titulo-anamnese" className="space-y-4">
      <h2 id="titulo-anamnese" className="text-lg font-semibold">
        Anamnese dermatológica
      </h2>
      <p className="text-muted-foreground text-sm">
        Fototipo {paciente?.fototipo ?? 'não informado'} e alergias (
        {paciente?.alergias || 'nenhuma informada'}) vêm do cadastro do paciente.
      </p>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          salvar.mutate({ path: { pacienteId }, body: { versao, campos: dados } });
        }}
      >
        {salvar.error && (
          <p role="alert" className="text-destructive text-sm">
            {mensagemDeErro(salvar.error)}
          </p>
        )}
        <fieldset className="space-y-2" disabled={!podeEditar}>
          <legend className="text-sm font-medium">Histórico e proteção solar</legend>
          {PERGUNTAS.map((p) => (
            <label key={p.campo} className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                className="size-4"
                checked={dados[p.campo] ?? false}
                onChange={(e) => setDados((d) => ({ ...d, [p.campo]: e.target.checked }))}
              />
              {p.rotulo}
            </label>
          ))}
        </fieldset>
        <div className="grid gap-3 md:grid-cols-2">
          {CAMPOS_DE_TEXTO.map(({ campo, rotulo, longo }) =>
            longo ? (
              <Campo key={campo} id={`anamnese-${campo}`} rotulo={rotulo} className="md:col-span-2">
                <textarea
                  id={`anamnese-${campo}`}
                  rows={2}
                  maxLength={2000}
                  disabled={!podeEditar}
                  className="border-input bg-background focus-visible:ring-ring/50 w-full rounded-md border px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]"
                  value={dados[campo] ?? ''}
                  onChange={(e) => setDados((d) => ({ ...d, [campo]: e.target.value }))}
                />
              </Campo>
            ) : (
              <CampoTexto
                key={campo}
                id={`anamnese-${campo}`}
                rotulo={rotulo}
                maxLength={200}
                disabled={!podeEditar}
                value={dados[campo] ?? ''}
                onChange={(e) => setDados((d) => ({ ...d, [campo]: e.target.value }))}
              />
            ),
          )}
        </div>
        {podeEditar && (
          <Button type="submit" disabled={!mudou || salvar.isPending}>
            Salvar anamnese
          </Button>
        )}
      </form>
    </section>
  );
}
