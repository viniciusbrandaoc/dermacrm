import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { Plus, Smartphone } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useLocation, useNavigate } from 'react-router';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import { confirmarTotpMutation, entrarMutation } from '@/api/gerado/@tanstack/react-query.gen';
import type { LoginResponse } from '@/api/gerado/types.gen';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { useSessao } from '@/stores/sessao';

const esquemaLogin = z.object({
  email: z.email('Informe um email válido'),
  senha: z.string().min(1, 'Informe a senha'),
});
const esquemaCodigo = z.object({ codigo: z.string().regex(/^\d{6}$/, 'Informe os 6 dígitos do app') });

type Desafio = { etapa: 'TOTP' | 'CONFIGURAR_TOTP'; desafio: string; uri?: string; segredo?: string };

export function PaginaEntrar() {
  const [desafio, setDesafio] = useState<Desafio | null>(null);
  const entrar = useSessao((s) => s.entrar);
  const navegar = useNavigate();
  const destino = (useLocation().state as { de?: string } | null)?.de ?? '/';

  function concluir(r: LoginResponse) {
    if (r.etapa === 'CONCLUIDO' && r.tokenAcesso && r.usuario) {
      entrar(r.tokenAcesso, r.usuario);
      void navegar(destino, { replace: true });
    } else if ((r.etapa === 'TOTP' || r.etapa === 'CONFIGURAR_TOTP') && r.desafio) {
      setDesafio({ etapa: r.etapa, desafio: r.desafio, uri: r.otpauthUri, segredo: r.segredoTotp });
    }
  }

  return (
    <main className="flex min-h-svh flex-col bg-white md:flex-row">
      <section className="bg-sidebar text-sidebar-foreground relative flex flex-1 flex-col justify-between gap-10 overflow-hidden p-8 md:basis-1/2 md:p-16">
        <div
          aria-hidden="true"
          className="absolute right-[-40px] bottom-10 hidden w-[420px] flex-col gap-2.5 md:flex"
        >
          <div className="bg-primary h-14 rounded-[28px]" />
          <div className="bg-brand-accent ml-[70px] h-11 rounded-[22px]" />
          <div className="bg-ring ml-[140px] h-8 rounded-2xl" />
        </div>
        <div
          aria-hidden="true"
          className="bg-highlight absolute right-[90px] bottom-[170px] hidden size-[110px] rounded-full md:block"
        />
        <div className="relative flex items-center gap-2.5">
          <div
            aria-hidden="true"
            className="bg-highlight text-highlight-foreground grid size-10 place-items-center rounded-xl"
          >
            <Plus className="size-[22px]" strokeWidth={2.4} />
          </div>
          <h1 className="text-[22px] font-extrabold text-white">DermaCRM</h1>
        </div>
        <div className="relative hidden max-w-[460px] flex-col gap-4 md:flex">
          <p className="text-[44px] leading-[1.1] font-extrabold text-white">
            Da agenda ao retorno, o paciente inteiro em um só lugar.
          </p>
          <p className="text-base leading-relaxed text-[#e3d3e9]">
            Agenda, prontuário dermatológico com mapa corporal, pacotes, relacionamento e financeiro para
            clínicas de dermatologia.
          </p>
        </div>
        <p className="relative hidden text-[13px] text-[#e3d3e9] md:block">
          Dados de saúde protegidos conforme a LGPD · acesso auditado
        </p>
      </section>
      <section className="grid flex-1 place-items-center p-8 md:basis-1/2 md:p-16">
        <div className="w-full max-w-[400px] space-y-5">
          <div className="space-y-1.5">
            <h2 className="text-[28px] font-extrabold">{desafio ? 'Confirme seu acesso' : 'Entrar'}</h2>
            <p className="text-muted-foreground text-[15px]">
              {desafio ? 'Confirme com o código do seu app autenticador.' : 'Entre com seu email e senha.'}
            </p>
          </div>
          {desafio ? (
            <FormularioCodigo desafio={desafio} aoConcluir={concluir} aoVoltar={() => setDesafio(null)} />
          ) : (
            <FormularioLogin aoConcluir={concluir} />
          )}
          <div className="bg-background flex gap-3 rounded-xl p-3.5">
            <Smartphone aria-hidden="true" className="text-primary size-[22px] shrink-0" />
            <p className="text-[13px] leading-normal">
              Médicos e administradores confirmam o acesso com o código de 6 dígitos do aplicativo
              autenticador.
            </p>
          </div>
        </div>
      </section>
    </main>
  );
}

function FormularioLogin({ aoConcluir }: { aoConcluir: (r: LoginResponse) => void }) {
  const form = useForm<z.infer<typeof esquemaLogin>>({ resolver: zodResolver(esquemaLogin) });
  const login = useMutation({ ...entrarMutation(), onSuccess: aoConcluir });
  const erros = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-4"
      onSubmit={form.handleSubmit((dados) => login.mutate({ body: dados }))}
    >
      {login.isError && (
        <Alert variant="destructive" role="alert">
          <AlertDescription>{mensagemDeErro(login.error)}</AlertDescription>
        </Alert>
      )}
      <div className="space-y-2">
        <Label htmlFor="email">Email</Label>
        <Input
          id="email"
          type="email"
          autoComplete="username"
          aria-invalid={!!erros.email}
          aria-describedby="email-erro"
          {...form.register('email')}
        />
        {erros.email && (
          <p id="email-erro" className="text-destructive text-sm">
            {erros.email.message}
          </p>
        )}
      </div>
      <div className="space-y-2">
        <Label htmlFor="senha">Senha</Label>
        <Input
          id="senha"
          type="password"
          autoComplete="current-password"
          aria-invalid={!!erros.senha}
          aria-describedby="senha-erro"
          {...form.register('senha')}
        />
        {erros.senha && (
          <p id="senha-erro" className="text-destructive text-sm">
            {erros.senha.message}
          </p>
        )}
      </div>
      <Button type="submit" className="w-full" disabled={login.isPending}>
        {login.isPending ? 'Entrando...' : 'Entrar'}
      </Button>
      <p className="text-center text-sm">
        <Link to="/esqueci-senha" className="underline underline-offset-4">
          Esqueci minha senha
        </Link>
      </p>
    </form>
  );
}

function FormularioCodigo({
  desafio,
  aoConcluir,
  aoVoltar,
}: {
  desafio: Desafio;
  aoConcluir: (r: LoginResponse) => void;
  aoVoltar: () => void;
}) {
  const form = useForm<z.infer<typeof esquemaCodigo>>({ resolver: zodResolver(esquemaCodigo) });
  const confirmar = useMutation({ ...confirmarTotpMutation(), onSuccess: aoConcluir });
  const erro = form.formState.errors.codigo;
  return (
    <form
      noValidate
      className="space-y-4"
      onSubmit={form.handleSubmit(({ codigo }) =>
        confirmar.mutate({ body: { desafio: desafio.desafio, codigo } }),
      )}
    >
      {desafio.etapa === 'CONFIGURAR_TOTP' && desafio.uri && (
        <div className="space-y-2 text-sm">
          <p>
            Seu perfil exige segundo fator. Escaneie o QR code no app autenticador (Google Authenticator,
            Authy ou similar):
          </p>
          <div className="flex justify-center rounded-md bg-white p-3">
            <QRCodeSVG value={desafio.uri} size={168} title="QR code para o app autenticador" />
          </div>
          <p>
            Ou digite a chave: <code className="bg-muted rounded px-1 break-all">{desafio.segredo}</code>
          </p>
        </div>
      )}
      {confirmar.isError && (
        <Alert variant="destructive" role="alert">
          <AlertDescription>{mensagemDeErro(confirmar.error)}</AlertDescription>
        </Alert>
      )}
      <div className="space-y-2">
        <Label htmlFor="codigo">Código de 6 dígitos</Label>
        <Input
          id="codigo"
          inputMode="numeric"
          autoComplete="one-time-code"
          maxLength={6}
          aria-invalid={!!erro}
          aria-describedby="codigo-erro"
          {...form.register('codigo')}
        />
        {erro && (
          <p id="codigo-erro" className="text-destructive text-sm">
            {erro.message}
          </p>
        )}
      </div>
      <Button type="submit" className="w-full" disabled={confirmar.isPending}>
        {confirmar.isPending ? 'Confirmando...' : 'Confirmar'}
      </Button>
      <Button type="button" variant="ghost" className="w-full" onClick={aoVoltar}>
        Voltar
      </Button>
    </form>
  );
}
