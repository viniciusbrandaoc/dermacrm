import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { StatusDoSistema } from '@/features/sistema/StatusDoSistema';

export function PaginaInicial() {
  return (
    <main className="mx-auto flex min-h-svh max-w-xl items-center p-6">
      <Card className="w-full">
        <CardHeader>
          <CardTitle>
            <h1 className="text-2xl">DermaCRM</h1>
          </CardTitle>
          <CardDescription>CRM médico para clínicas dermatológicas.</CardDescription>
        </CardHeader>
        <CardContent>
          <StatusDoSistema />
        </CardContent>
      </Card>
    </main>
  );
}
