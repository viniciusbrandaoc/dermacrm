import { useState } from 'react';
import { Abas } from '@/components/Abas';
import { AbaCatalogo } from './AbaCatalogo';
import { AbaModelos } from './AbaModelos';
import { AbaProdutos } from './AbaProdutos';

type Aba = 'catalogo' | 'produtos' | 'modelos';

/** Procedimentos: catálogo, produtos e modelos de termo. Quem decide o que pode editar é a API. */
export function PaginaProcedimentos() {
  const [aba, setAba] = useState<Aba>('catalogo');
  return (
    <section>
      <Abas
        nome="Procedimentos"
        ativa={aba}
        aoMudar={setAba}
        abas={[
          { valor: 'catalogo', rotulo: 'Catálogo' },
          { valor: 'produtos', rotulo: 'Produtos' },
          { valor: 'modelos', rotulo: 'Modelos de termo' },
        ]}
      >
        {aba === 'catalogo' && <AbaCatalogo />}
        {aba === 'produtos' && <AbaProdutos />}
        {aba === 'modelos' && <AbaModelos />}
      </Abas>
    </section>
  );
}
