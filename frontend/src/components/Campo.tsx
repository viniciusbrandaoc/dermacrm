import type { ComponentProps, ReactNode } from 'react';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';

/** Campo com rótulo e mensagem de erro ligada por aria-describedby (WCAG). */
export function Campo({
  id,
  rotulo,
  erro,
  children,
  className,
}: {
  id: string;
  rotulo: string;
  erro?: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={cn('space-y-2', className)}>
      <Label htmlFor={id}>{rotulo}</Label>
      {children}
      {erro && (
        <p id={`${id}-erro`} className="text-destructive text-sm">
          {erro}
        </p>
      )}
    </div>
  );
}

export function CampoTexto({
  id,
  rotulo,
  erro,
  className,
  ...props
}: ComponentProps<typeof Input> & { id: string; rotulo: string; erro?: string }) {
  return (
    <Campo id={id} rotulo={rotulo} erro={erro} className={className}>
      <Input id={id} aria-invalid={!!erro} aria-describedby={erro ? `${id}-erro` : undefined} {...props} />
    </Campo>
  );
}

export const classeSelect =
  'border-input bg-card focus-visible:border-ring focus-visible:ring-ring/50 h-[42px] w-full rounded-[10px] border px-3 text-sm outline-none focus-visible:ring-[3px]';
