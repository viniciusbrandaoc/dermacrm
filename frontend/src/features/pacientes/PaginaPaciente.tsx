import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useNavigate, useParams } from 'react-router';
import { toast } from 'sonner';
import { z } from 'zod';
import { codigoDeErro, mensagemDeErro } from '@/api/erros';
import {
  atualizarPacienteMutation,
  buscarPacientesQueryKey,
  criarPacienteMutation,
  obterPacienteOptions,
  obterPacienteQueryKey,
} from '@/api/gerado/@tanstack/react-query.gen';
import { consultarCep } from '@/api/gerado/sdk.gen';
import type { PacienteDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Carregando, ErroAoCarregar } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Abas, type DefinicaoDeAba } from '@/components/Abas';
import { FinanceiroDoPaciente } from '@/features/financeiro/FinanceiroDoPaciente';
import { PacotesDoPaciente } from '@/features/procedimentos/PacotesDoPaciente';
import { TermosDoPaciente } from '@/features/procedimentos/TermosDoPaciente';
import { BotaoExportarDados } from '@/features/lgpd/BotaoExportarDados';
import { PedidosDoTitular } from '@/features/lgpd/PedidosDoTitular';
import { LinhaDoTempo } from './LinhaDoTempo';
import { apenasDigitos, cpfValido, formatarCpf, formatarTelefone } from '@/lib/mascaras';
import { useSessao } from '@/stores/sessao';

type AbaDoPaciente = 'cadastro' | 'linha-do-tempo' | 'pacotes' | 'termos' | 'financeiro' | 'pedidos';

const SEXOS = {
  FEMININO: 'Feminino',
  MASCULINO: 'Masculino',
  OUTRO: 'Outro',
  NAO_INFORMADO: 'Prefere não informar',
} as const;
const FOTOTIPOS = {
  I: 'I · sempre queima, nunca bronzeia',
  II: 'II · sempre queima, bronzeia pouco',
  III: 'III · queima pouco, bronzeia',
  IV: 'IV · raramente queima, bronzeia bem',
  V: 'V · muito raramente queima',
  VI: 'VI · nunca queima',
} as const;

const hoje = () => new Date().toISOString().slice(0, 10);
const esquema = z.object({
  nome: z.string().trim().min(3, 'Informe o nome completo').max(160),
  nomeSocial: z.string().max(160),
  dataNascimento: z
    .string()
    .min(1, 'Informe a data de nascimento')
    .refine((d) => d < hoje(), 'A data precisa ser no passado'),
  sexo: z.enum(['FEMININO', 'MASCULINO', 'OUTRO', 'NAO_INFORMADO']),
  cpf: z.string().refine((v) => v === '' || cpfValido(v), 'CPF inválido'),
  telefone: z.string().refine((v) => v.replace(/\D/g, '').length >= 10, 'Telefone com DDD'),
  email: z.union([z.literal(''), z.email('Email inválido')]),
  cep: z.string().regex(/^(\d{8})?$/, 'CEP com 8 dígitos'),
  logradouro: z.string().max(160),
  numero: z.string().max(20),
  complemento: z.string().max(80),
  bairro: z.string().max(80),
  cidade: z.string().max(80),
  uf: z.string().regex(/^([A-Z]{2})?$/, 'UF com 2 letras maiúsculas'),
  fototipo: z.union([z.literal(''), z.enum(['I', 'II', 'III', 'IV', 'V', 'VI'])]),
  alergias: z.string().max(1000),
  convenio: z.string().max(80),
  numeroCarteirinha: z.string().max(40),
  observacoes: z.string().max(2000),
  consentimentoLgpd: z.boolean(),
  consentimentoImagem: z.boolean(),
  ativo: z.boolean(),
});
type Dados = z.infer<typeof esquema>;

function valoresIniciais(p?: PacienteDto): Dados {
  return {
    nome: p?.nome ?? '',
    nomeSocial: p?.nomeSocial ?? '',
    dataNascimento: p?.dataNascimento ?? '',
    sexo: p?.sexo ?? 'NAO_INFORMADO',
    cpf: p?.cpf ?? '',
    telefone: p?.telefone ?? '',
    email: p?.email ?? '',
    cep: p?.cep ?? '',
    logradouro: p?.logradouro ?? '',
    numero: p?.numero ?? '',
    complemento: p?.complemento ?? '',
    bairro: p?.bairro ?? '',
    cidade: p?.cidade ?? '',
    uf: p?.uf ?? '',
    fototipo: p?.fototipo ?? '',
    alergias: p?.alergias ?? '',
    convenio: p?.convenio ?? '',
    numeroCarteirinha: p?.numeroCarteirinha ?? '',
    observacoes: p?.observacoes ?? '',
    consentimentoLgpd: p?.consentimentoLgpd ?? false,
    consentimentoImagem: p?.consentimentoImagem ?? false,
    ativo: p?.ativo ?? true,
  };
}

/** /pacientes/novo cadastra; /pacientes/:id mostra e edita. */
export function PaginaPaciente() {
  const { id } = useParams();
  const novo = !id || id === 'novo';
  const consulta = useQuery({ ...obterPacienteOptions({ path: { id: id ?? '' } }), enabled: !novo });
  const podeVerProntuario = useSessao((s) => s.pode('PRONTUARIO_LER') || s.pode('PRONTUARIO_LER_LIMITADO'));
  const podeVerAgenda = useSessao((s) => s.pode('AGENDA_LER'));
  const podeVerPacotes = useSessao((s) => s.pode('PACOTE_LER'));
  const podeVerTermos = useSessao((s) => s.pode('TERMO_ASSINAR'));
  const podeVerFinanceiro = useSessao((s) => s.pode('ORCAMENTO_LER') || s.pode('COBRANCA_LER'));
  const [aba, setAba] = useState<AbaDoPaciente>('cadastro');
  const abas: DefinicaoDeAba<AbaDoPaciente>[] = [
    { valor: 'cadastro', rotulo: 'Cadastro' },
    ...(podeVerAgenda ? [{ valor: 'linha-do-tempo' as const, rotulo: 'Linha do tempo' }] : []),
    ...(podeVerPacotes ? [{ valor: 'pacotes' as const, rotulo: 'Pacotes' }] : []),
    ...(podeVerTermos ? [{ valor: 'termos' as const, rotulo: 'Termos' }] : []),
    ...(podeVerFinanceiro ? [{ valor: 'financeiro' as const, rotulo: 'Financeiro' }] : []),
  ];
  abas.push({ valor: 'pedidos', rotulo: 'Pedidos do titular' });
  const abaAtiva = abas.some((a) => a.valor === aba) ? aba : 'cadastro';
  return (
    <section className="max-w-4xl">
      <Link
        to="/pacientes"
        className="text-muted-foreground mb-3 inline-flex items-center gap-1 text-sm hover:underline"
      >
        <ArrowLeft aria-hidden="true" className="size-4" /> Pacientes
      </Link>
      {novo ? (
        <>
          <h1 className="mb-4 text-2xl font-semibold">Novo paciente</h1>
          <FormularioPaciente />
        </>
      ) : consulta.isPending ? (
        <Carregando rotulo="Carregando paciente" />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : (
        <>
          <div className="mb-4 flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-semibold">{consulta.data.nomeSocial ?? consulta.data.nome}</h1>
            <Badge variant="outline">{consulta.data.idade} anos</Badge>
            {!consulta.data.ativo && <Badge variant="secondary">Inativo</Badge>}
            <BotaoExportarDados pacienteId={id ?? ''} />
            {podeVerProntuario && (
              <Button variant="outline" size="sm" className="ml-auto" asChild>
                <Link to={`/pacientes/${id}/prontuario`}>Abrir prontuário</Link>
              </Button>
            )}
          </div>
          <Abas nome="Seções do paciente" abas={abas} ativa={abaAtiva} aoMudar={setAba}>
            {abaAtiva === 'linha-do-tempo' && <LinhaDoTempo pacienteId={id ?? ''} />}
            {abaAtiva === 'pacotes' && <PacotesDoPaciente pacienteId={id ?? ''} />}
            {abaAtiva === 'termos' && <TermosDoPaciente pacienteId={id ?? ''} />}
            {abaAtiva === 'financeiro' && <FinanceiroDoPaciente pacienteId={id ?? ''} />}
            {abaAtiva === 'pedidos' && <PedidosDoTitular pacienteId={id ?? ''} />}
            {abaAtiva === 'cadastro' && <FormularioPaciente paciente={consulta.data} />}
          </Abas>
        </>
      )}
    </section>
  );
}

function FormularioPaciente({ paciente }: { paciente?: PacienteDto }) {
  const podeEditar = useSessao((s) => s.pode('PACIENTE_EDITAR'));
  const queryClient = useQueryClient();
  const navegar = useNavigate();
  const [buscandoCep, setBuscandoCep] = useState(false);
  const form = useForm<Dados>({ resolver: zodResolver(esquema), defaultValues: valoresIniciais(paciente) });
  const er = form.formState.errors;

  const aoSalvar = (salvo: PacienteDto) => {
    void queryClient.invalidateQueries({ queryKey: buscarPacientesQueryKey() });
    if (salvo.id) queryClient.setQueryData(obterPacienteQueryKey({ path: { id: salvo.id } }), salvo);
    form.reset(valoresIniciais(salvo));
    toast.success(paciente ? 'Cadastro atualizado' : 'Paciente cadastrado');
    if (!paciente && salvo.id) void navegar(`/pacientes/${salvo.id}`, { replace: true });
  };
  const aoFalhar = (e: unknown) => {
    if (codigoDeErro(e) === 'cpf-em-uso')
      form.setError('cpf', { message: 'Já existe um paciente com este CPF' });
  };
  const criar = useMutation({ ...criarPacienteMutation(), onSuccess: aoSalvar, onError: aoFalhar });
  const atualizar = useMutation({ ...atualizarPacienteMutation(), onSuccess: aoSalvar, onError: aoFalhar });
  const salvando = criar.isPending || atualizar.isPending;
  const erro = criar.error ?? atualizar.error;

  async function preencherCep() {
    const cep = form.getValues('cep');
    if (!/^\d{8}$/.test(cep)) {
      form.setError('cep', { message: 'CEP com 8 dígitos' });
      return;
    }
    setBuscandoCep(true);
    try {
      const { data } = await consultarCep({ path: { cep }, throwOnError: true });
      form.setValue('logradouro', data.logradouro ?? '', { shouldDirty: true });
      form.setValue('bairro', data.bairro ?? '', { shouldDirty: true });
      form.setValue('cidade', data.cidade ?? '', { shouldDirty: true });
      form.setValue('uf', data.uf ?? '', { shouldDirty: true });
      form.clearErrors('cep');
      form.setFocus('numero');
    } catch {
      toast.error('CEP não encontrado. Preencha o endereço à mão.');
    } finally {
      setBuscandoCep(false);
    }
  }

  function enviar(d: Dados) {
    const ou = (v: string) => (v.trim() === '' ? undefined : v.trim());
    const body = {
      ...d,
      nomeSocial: ou(d.nomeSocial),
      cpf: ou(d.cpf),
      email: ou(d.email),
      cep: ou(d.cep),
      logradouro: ou(d.logradouro),
      numero: ou(d.numero),
      complemento: ou(d.complemento),
      bairro: ou(d.bairro),
      cidade: ou(d.cidade),
      uf: ou(d.uf),
      fototipo: d.fototipo === '' ? undefined : d.fototipo,
      alergias: ou(d.alergias),
      convenio: ou(d.convenio),
      numeroCarteirinha: ou(d.numeroCarteirinha),
      observacoes: ou(d.observacoes),
    };
    if (paciente?.id) atualizar.mutate({ path: { id: paciente.id }, body });
    else criar.mutate({ body });
  }

  const cpf = form.register('cpf');
  const telefone = form.register('telefone');
  const cep = form.register('cep');

  return (
    <form noValidate onSubmit={form.handleSubmit(enviar)} className="space-y-4">
      {erro && codigoDeErro(erro) !== 'cpf-em-uso' && (
        <p role="alert" className="text-destructive">
          {mensagemDeErro(erro)}
        </p>
      )}
      <fieldset disabled={!podeEditar || salvando} className="space-y-4">
        <Card>
          <CardHeader>
            <CardTitle>
              <h2>Identificação</h2>
            </CardTitle>
          </CardHeader>
          <CardContent className="grid gap-3 sm:grid-cols-2">
            <CampoTexto
              id="nome"
              rotulo="Nome completo"
              autoComplete="off"
              erro={er.nome?.message}
              {...form.register('nome')}
            />
            <CampoTexto id="nomeSocial" rotulo="Nome social (opcional)" {...form.register('nomeSocial')} />
            <CampoTexto
              id="dataNascimento"
              rotulo="Data de nascimento"
              type="date"
              max={hoje()}
              erro={er.dataNascimento?.message}
              {...form.register('dataNascimento')}
            />
            <Campo id="sexo" rotulo="Sexo">
              <select id="sexo" className={classeSelect} {...form.register('sexo')}>
                {Object.entries(SEXOS).map(([v, r]) => (
                  <option key={v} value={v}>
                    {r}
                  </option>
                ))}
              </select>
            </Campo>
            <CampoTexto
              id="cpf"
              rotulo="CPF (opcional)"
              inputMode="numeric"
              placeholder="000.000.000-00"
              erro={er.cpf?.message}
              {...cpf}
              onChange={(e) => {
                e.target.value = formatarCpf(e.target.value);
                void cpf.onChange(e);
              }}
            />
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>
              <h2>Contato e endereço</h2>
            </CardTitle>
          </CardHeader>
          <CardContent className="grid gap-3 sm:grid-cols-6">
            <CampoTexto
              id="telefone"
              rotulo="Telefone (WhatsApp)"
              inputMode="tel"
              placeholder="(61) 99999-0000"
              className="sm:col-span-3"
              erro={er.telefone?.message}
              {...telefone}
              onChange={(e) => {
                e.target.value = formatarTelefone(e.target.value);
                void telefone.onChange(e);
              }}
            />
            <CampoTexto
              id="email"
              rotulo="Email"
              type="email"
              className="sm:col-span-3"
              erro={er.email?.message}
              {...form.register('email')}
            />
            <div className="flex items-end gap-2 sm:col-span-2">
              <CampoTexto
                id="cep"
                rotulo="CEP"
                inputMode="numeric"
                className="flex-1"
                erro={er.cep?.message}
                {...cep}
                onChange={(e) => {
                  e.target.value = apenasDigitos(e.target.value, 8);
                  void cep.onChange(e);
                }}
              />
              <Button
                type="button"
                variant="outline"
                onClick={() => void preencherCep()}
                disabled={buscandoCep}
                className={er.cep ? 'mb-7' : ''}
              >
                {buscandoCep ? 'Buscando...' : 'Buscar CEP'}
              </Button>
            </div>
            <CampoTexto
              id="logradouro"
              rotulo="Logradouro"
              className="sm:col-span-4"
              {...form.register('logradouro')}
            />
            <CampoTexto id="numero" rotulo="Número" className="sm:col-span-2" {...form.register('numero')} />
            <CampoTexto
              id="complemento"
              rotulo="Complemento"
              className="sm:col-span-4"
              {...form.register('complemento')}
            />
            <CampoTexto id="bairro" rotulo="Bairro" className="sm:col-span-2" {...form.register('bairro')} />
            <CampoTexto id="cidade" rotulo="Cidade" className="sm:col-span-4" {...form.register('cidade')} />
            <CampoTexto
              id="uf"
              rotulo="UF"
              maxLength={2}
              className="sm:col-span-2"
              erro={er.uf?.message}
              {...form.register('uf')}
            />
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>
              <h2>Dados dermatológicos e convênio</h2>
            </CardTitle>
          </CardHeader>
          <CardContent className="grid gap-3 sm:grid-cols-2">
            <Campo id="fototipo" rotulo="Fototipo de Fitzpatrick">
              <select id="fototipo" className={classeSelect} {...form.register('fototipo')}>
                <option value="">Não avaliado</option>
                {Object.entries(FOTOTIPOS).map(([v, r]) => (
                  <option key={v} value={v}>
                    {r}
                  </option>
                ))}
              </select>
            </Campo>
            <CampoTexto
              id="alergias"
              rotulo="Alergias"
              placeholder="Ex.: dipirona, látex"
              {...form.register('alergias')}
            />
            <CampoTexto
              id="convenio"
              rotulo="Convênio"
              placeholder="Particular"
              {...form.register('convenio')}
            />
            <CampoTexto
              id="numeroCarteirinha"
              rotulo="Número da carteirinha"
              {...form.register('numeroCarteirinha')}
            />
            <Campo id="observacoes" rotulo="Observações do cadastro" className="sm:col-span-2">
              <textarea
                id="observacoes"
                rows={3}
                className="border-input focus-visible:ring-ring/50 w-full rounded-md border bg-transparent px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]"
                {...form.register('observacoes')}
              />
            </Campo>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>
              <h2>Consentimentos (LGPD)</h2>
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3 text-sm">
            <label className="flex items-start gap-2">
              <input type="checkbox" className="mt-0.5 size-4" {...form.register('consentimentoLgpd')} />
              <span>
                O paciente autorizou o tratamento dos seus dados pessoais e de saúde para o atendimento.
                {paciente?.consentimentoLgpdEm && (
                  <span className="text-muted-foreground block">
                    Registrado em {new Date(paciente.consentimentoLgpdEm).toLocaleString('pt-BR')}
                  </span>
                )}
              </span>
            </label>
            <label className="flex items-start gap-2">
              <input type="checkbox" className="mt-0.5 size-4" {...form.register('consentimentoImagem')} />
              <span>
                O paciente autorizou o uso de imagem em divulgação.
                {paciente?.consentimentoImagemEm && (
                  <span className="text-muted-foreground block">
                    Registrado em {new Date(paciente.consentimentoImagemEm).toLocaleString('pt-BR')}
                  </span>
                )}
              </span>
            </label>
            {paciente && (
              <label className="flex items-center gap-2">
                <input type="checkbox" className="size-4" {...form.register('ativo')} /> Cadastro ativo
              </label>
            )}
          </CardContent>
        </Card>
      </fieldset>

      {podeEditar && (
        <div className="flex gap-2">
          <Button type="submit" disabled={salvando || (!!paciente && !form.formState.isDirty)}>
            {salvando ? 'Salvando...' : paciente ? 'Salvar alterações' : 'Cadastrar paciente'}
          </Button>
          <Button type="button" variant="ghost" onClick={() => void navegar('/pacientes')}>
            Cancelar
          </Button>
        </div>
      )}
    </form>
  );
}
