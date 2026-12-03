import { cn } from '@/lib/utils';
import { STATUS, type Status } from './agenda';

/** Status da agenda em pílula suave: bolinha, nome escrito e par de cores com contraste AA. */
export function StatusPilula({ status, className }: { status: Status; className?: string }) {
  const { rotulo, fundo, texto } = STATUS[status];
  return (
    <span
      data-slot="status-pilula"
      style={{ backgroundColor: fundo, color: texto }}
      className={cn(
        'inline-flex h-7 w-fit items-center gap-1.5 rounded-full border border-current/20 px-3 text-xs font-semibold whitespace-nowrap',
        className,
      )}
    >
      <span aria-hidden="true" className="size-2 rounded-full bg-current" />
      {rotulo}
    </span>
  );
}
