import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, useSearchParams } from 'react-router';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import { esqueciSenhaMutation, redefinirSenhaMutation } from '@/api/gerado/@tanstack/react-query.gen';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';

function Moldura({ titulo, children }: { titulo: string; children: React.ReactNode }) {
  return (
    <main className="bg-muted/40 flex min-h-svh items-center justify-center p-4">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>
            <h1 className="text-xl">{titulo}</h1>
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">{children}</CardContent>
      </Card>
    </main>
  );
}

const esquemaEmail = z.object({ email: z.email('Informe um email válido') });

export function PaginaEsqueciSenha() {
  const form = useForm<z.infer<typeof esquemaEmail>>({ resolver: zodResolver(esquemaEmail) });
  const pedir = useMutation(esqueciSenhaMutation());
  const erro = form.formState.errors.email;
  return (
    <Moldura titulo="Recuperar senha">
      {pedir.isSuccess ? (
        <Alert role="status">
          <AlertDescription>
            Se o email estiver cadastrado, você vai receber um link para criar uma nova senha.
          </AlertDescription>
        </Alert>
      ) : (
        <form noValidate className="space-y-4" onSubmit={form.handleSubmit((body) => pedir.mutate({ body }))}>
          {pedir.isError && (
            <Alert variant="destructive" role="alert">
              <AlertDescription>{mensagemDeErro(pedir.error)}</AlertDescription>
            </Alert>
          )}
          <div className="space-y-2">
            <Label htmlFor="email">Email</Label>
            <Input
              id="email"
              type="email"
              aria-invalid={!!erro}
              aria-describedby="email-erro"
              {...form.register('email')}
            />
            {erro && (
              <p id="email-erro" className="text-destructive text-sm">
                {erro.message}
              </p>
            )}
          </div>
          <Button type="submit" className="w-full" disabled={pedir.isPending}>
            Enviar link
          </Button>
        </form>
      )}
      <p className="text-center text-sm">
        <Link to="/entrar" className="underline underline-offset-4">
          Voltar para o login
        </Link>
      </p>
    </Moldura>
  );
}

const esquemaSenha = z
  .object({
    novaSenha: z
      .string()
      .regex(/^(?=.*[A-Za-z])(?=.*\d).{10,72}$/, 'Use de 10 a 72 caracteres, com letras e números'),
    confirmacao: z.string(),
  })
  .refine((d) => d.novaSenha === d.confirmacao, { path: ['confirmacao'], message: 'As senhas não conferem' });

export function PaginaRedefinirSenha() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const form = useForm<z.infer<typeof esquemaSenha>>({ resolver: zodResolver(esquemaSenha) });
  const redefinir = useMutation(redefinirSenhaMutation());
  const erros = form.formState.errors;
  if (!token) {
    return (
      <Moldura titulo="Definir senha">
        <Alert variant="destructive" role="alert">
          <AlertDescription>Link inválido. Peça um novo em “Esqueci minha senha”.</AlertDescription>
        </Alert>
      </Moldura>
    );
  }
  return (
    <Moldura titulo="Definir senha">
      {redefinir.isSuccess ? (
        <Alert role="status">
          <AlertDescription>
            Senha definida.{' '}
            <Link to="/entrar" className="underline">
              Entrar
            </Link>
          </AlertDescription>
        </Alert>
      ) : (
        <form
          noValidate
          className="space-y-4"
          onSubmit={form.handleSubmit(({ novaSenha }) => redefinir.mutate({ body: { token, novaSenha } }))}
        >
          {redefinir.isError && (
            <Alert variant="destructive" role="alert">
              <AlertDescription>{mensagemDeErro(redefinir.error)}</AlertDescription>
            </Alert>
          )}
          <div className="space-y-2">
            <Label htmlFor="novaSenha">Nova senha</Label>
            <Input
              id="novaSenha"
              type="password"
              autoComplete="new-password"
              aria-invalid={!!erros.novaSenha}
              aria-describedby="nova-erro"
              {...form.register('novaSenha')}
            />
            {erros.novaSenha && (
              <p id="nova-erro" className="text-destructive text-sm">
                {erros.novaSenha.message}
              </p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="confirmacao">Repita a senha</Label>
            <Input
              id="confirmacao"
              type="password"
              autoComplete="new-password"
              aria-invalid={!!erros.confirmacao}
              aria-describedby="conf-erro"
              {...form.register('confirmacao')}
            />
            {erros.confirmacao && (
              <p id="conf-erro" className="text-destructive text-sm">
                {erros.confirmacao.message}
              </p>
            )}
          </div>
          <Button type="submit" className="w-full" disabled={redefinir.isPending}>
            Salvar senha
          </Button>
        </form>
      )}
    </Moldura>
  );
}
