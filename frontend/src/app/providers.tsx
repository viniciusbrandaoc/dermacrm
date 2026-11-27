import { QueryClientProvider } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { Toaster } from '@/components/ui/sonner';
import { criarQueryClient } from '@/lib/queryClient';

export function Providers({ children }: { children: ReactNode }) {
  const [client] = useState(criarQueryClient);
  return (
    <QueryClientProvider client={client}>
      {children}
      <Toaster richColors position="top-right" />
    </QueryClientProvider>
  );
}
