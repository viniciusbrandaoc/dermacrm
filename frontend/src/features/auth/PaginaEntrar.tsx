import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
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
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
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
    <main className="bg-muted/40 flex min-h-svh items-center justify-center p-4">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>
            <h1 className="text-2xl">DermaCRM</h1>
          </CardTitle>
          <CardDescription>
            {desafio ? 'Confirme com o código do seu app autenticador.' : 'Entre com seu email e senha.'}
          </CardDescription>
        </CardHeader>
        <CardContent>
          {desafio ? (
            <FormularioCodigo desafio={desafio} aoConcluir={concluir} aoVoltar={() => setDesafio(null)} />
          ) : (
            <FormularioLogin aoConcluir={concluir} />
          )}
        </CardContent>
      </Card>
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
