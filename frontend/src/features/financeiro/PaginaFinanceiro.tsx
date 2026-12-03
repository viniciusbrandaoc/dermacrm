import { useState } from 'react';
import { Abas, type DefinicaoDeAba } from '@/components/Abas';
import { useSessao } from '@/stores/sessao';
import { AbaCobrancas } from './AbaCobrancas';
import { AbaOrcamentos } from './AbaOrcamentos';
import { AbaRelatorios } from './AbaRelatorios';

type Aba = 'orcamentos' | 'cobrancas' | 'relatorios';

/** Financeiro: orçamentos, cobranças e relatórios. Cada aba só aparece para quem a API deixa usar. */
export function PaginaFinanceiro() {
  const verOrcamentos = useSessao((s) => s.pode('ORCAMENTO_LER'));
  const verCobrancas = useSessao((s) => s.pode('COBRANCA_LER'));
  const verRelatorios = useSessao((s) => s.pode('FINANCEIRO_LER'));
  const [aba, setAba] = useState<Aba>('orcamentos');
  const abas: DefinicaoDeAba<Aba>[] = [
    ...(verOrcamentos ? [{ valor: 'orcamentos' as const, rotulo: 'Orçamentos' }] : []),
    ...(verCobrancas ? [{ valor: 'cobrancas' as const, rotulo: 'Cobranças' }] : []),
    ...(verRelatorios ? [{ valor: 'relatorios' as const, rotulo: 'Relatórios' }] : []),
  ];
  const ativa = abas.find((a) => a.valor === aba)?.valor ?? abas[0]?.valor;
  if (!ativa) return null;
  return (
    <section>
      <Abas nome="Financeiro" abas={abas} ativa={ativa} aoMudar={setAba}>
        {ativa === 'orcamentos' && <AbaOrcamentos />}
        {ativa === 'cobrancas' && <AbaCobrancas />}
        {ativa === 'relatorios' && <AbaRelatorios />}
      </Abas>
    </section>
  );
}
