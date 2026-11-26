import { AlertCircle, Inbox } from 'lucide-react';
import type { ReactNode } from 'react';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';

/** Estados obrigatórios de toda tela com dados: carregando, vazio e erro. */
export function Carregando({ rotulo = 'Carregando' }: { rotulo?: string }) {
  return (
    <div role="status" aria-live="polite" aria-label={rotulo} className="space-y-2">
      <Skeleton className="h-6 w-1/3" />
      <Skeleton className="h-4 w-2/3" />
      <Skeleton className="h-4 w-1/2" />
      <span className="sr-only">{rotulo}</span>
    </div>
  );
}

export function Vazio({ titulo, children }: { titulo: string; children?: ReactNode }) {
  return (
    <div className="text-muted-foreground flex flex-col items-center gap-2 py-10 text-center">
      <Inbox aria-hidden="true" className="size-8" />
      <p className="text-foreground font-medium">{titulo}</p>
      {children}
    </div>
  );
}

export function ErroAoCarregar({
  mensagem,
  aoTentarDeNovo,
}: {
  mensagem?: string;
  aoTentarDeNovo?: () => void;
}) {
  return (
    <Alert variant="destructive" role="alert">
      <AlertCircle aria-hidden="true" />
      <AlertTitle>Não foi possível carregar</AlertTitle>
      <AlertDescription>
        <p>{mensagem ?? 'Verifique sua conexão e tente de novo.'}</p>
        {aoTentarDeNovo && (
          <Button variant="outline" size="sm" className="mt-2" onClick={aoTentarDeNovo}>
            Tentar de novo
          </Button>
        )}
      </AlertDescription>
    </Alert>
  );
}
