import type { MouseEvent } from 'react';
import type { LesaoDto } from '@/api/gerado/types.gen';
import { cn } from '@/lib/utils';
import { VISTAS, type Vista } from './prontuario';

const LARGURA = 200;
const ALTURA = 440;

/** Silhueta própria (frente e costas usam o mesmo contorno; as costas têm a linha da coluna). */
function Silhueta({ vista }: { vista: Vista }) {
  return (
    <g fill="#f3e6dc" stroke="#b9a090" strokeWidth={1.5}>
      <ellipse cx={100} cy={34} rx={22} ry={27} />
      <rect x={90} y={58} width={20} height={14} rx={4} />
      <path d="M62 74 Q100 64 138 74 L146 150 Q140 200 136 210 L64 210 Q60 200 54 150 Z" />
      <path d="M62 76 Q48 80 44 100 L30 200 Q28 214 34 222 L42 222 Q46 210 46 200 L62 120 Z" />
      <path d="M138 76 Q152 80 156 100 L170 200 Q172 214 166 222 L158 222 Q154 210 154 200 L138 120 Z" />
      <path d="M64 208 L136 208 L132 330 Q130 390 126 420 L106 420 L102 250 L98 250 L94 420 L74 420 Q70 390 68 330 Z" />
      {vista === 'COSTAS' && <path d="M100 74 L100 205" fill="none" strokeDasharray="4 4" />}
      {vista === 'FRENTE' && (
        <g fill="none" strokeWidth={1}>
          <path d="M92 30 Q94 28 96 30" />
          <path d="M104 30 Q106 28 108 30" />
          <path d="M95 46 Q100 49 105 46" />
        </g>
      )}
    </g>
  );
}

/**
 * Mapa corporal com as lesões marcadas. Clicar na figura (quem pode editar) devolve a posição em
 * porcentagem; cada lesão é um botão acessível pelo teclado.
 */
export function MapaCorporal({
  lesoes,
  selecionada,
  aoSelecionar,
  aoMarcar,
}: {
  lesoes: LesaoDto[];
  selecionada?: string;
  aoSelecionar: (l: LesaoDto) => void;
  aoMarcar?: (vista: Vista, x: number, y: number) => void;
}) {
  const marcar = (vista: Vista) => (e: MouseEvent<SVGSVGElement>) => {
    if (!aoMarcar || (e.target as Element).closest('[data-lesao]')) return;
    const caixa = e.currentTarget.getBoundingClientRect();
    const x = ((e.clientX - caixa.left) / caixa.width) * 100;
    const y = ((e.clientY - caixa.top) / caixa.height) * 100;
    aoMarcar(vista, Math.round(x * 10) / 10, Math.round(y * 10) / 10);
  };
  return (
    <div className="grid grid-cols-2 gap-2">
      {(Object.keys(VISTAS) as Vista[]).map((vista) => (
        <figure key={vista} className="flex flex-col items-center">
          <svg
            viewBox={`0 0 ${LARGURA} ${ALTURA}`}
            className={cn('h-auto w-full max-w-56', aoMarcar && 'cursor-crosshair')}
            role="group"
            aria-label={`Mapa corporal, ${VISTAS[vista].toLowerCase()}`}
            onClick={marcar(vista)}
          >
            <Silhueta vista={vista} />
            {lesoes
              .filter((l) => l.vista === vista)
              .map((l, i) => {
                const ativa = l.id === selecionada;
                const resolvida = l.situacao === 'RESOLVIDA';
                return (
                  <g
                    key={l.id}
                    data-lesao={l.id}
                    role="button"
                    tabIndex={0}
                    aria-pressed={ativa}
                    aria-label={`Lesão ${i + 1}: ${l.regiao}${resolvida ? ', resolvida' : ''}`}
                    className="cursor-pointer outline-none focus-visible:[&>circle]:stroke-[4]"
                    onClick={() => aoSelecionar(l)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        aoSelecionar(l);
                      }
                    }}
                  >
                    <circle
                      cx={((l.x ?? 0) / 100) * LARGURA}
                      cy={((l.y ?? 0) / 100) * ALTURA}
                      r={ativa ? 9 : 7}
                      className={`${resolvida ? 'fill-muted-foreground' : 'fill-destructive'} ${ativa ? 'stroke-foreground' : 'stroke-background'}`}
                      strokeWidth={ativa ? 3 : 2}
                    />
                  </g>
                );
              })}
          </svg>
          <figcaption className="text-muted-foreground text-xs">{VISTAS[vista]}</figcaption>
        </figure>
      ))}
    </div>
  );
}
