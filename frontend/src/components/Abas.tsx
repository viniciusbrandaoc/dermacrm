import type { ReactNode } from 'react';

export type DefinicaoDeAba<T extends string> = { valor: T; rotulo: string };

/** Abas acessíveis (role tablist). O conteúdo da aba ativa vai em `children`. */
export function Abas<T extends string>({
  nome,
  abas,
  ativa,
  aoMudar,
  children,
}: {
  nome: string;
  abas: DefinicaoDeAba<T>[];
  ativa: T;
  aoMudar: (valor: T) => void;
  children: ReactNode;
}) {
  return (
    <>
      <div role="tablist" aria-label={nome} className="mb-4 flex gap-1 border-b">
        {abas.map(({ valor, rotulo }) => (
          <button
            key={valor}
            type="button"
            role="tab"
            id={`aba-${valor}`}
            aria-selected={ativa === valor}
            aria-controls={`painel-${valor}`}
            className={`-mb-px border-b-2 px-3 py-2 text-sm font-medium ${
              ativa === valor ? 'border-primary text-foreground' : 'text-muted-foreground border-transparent'
            }`}
            onClick={() => aoMudar(valor)}
          >
            {rotulo}
          </button>
        ))}
      </div>
      <div role="tabpanel" id={`painel-${ativa}`} aria-labelledby={`aba-${ativa}`}>
        {children}
      </div>
    </>
  );
}
