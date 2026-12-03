package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.financeiro.FinanceiroApi;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class FinanceiroApiImpl implements FinanceiroApi {

    private final RelatoriosService relatorios;

    FinanceiroApiImpl(RelatoriosService relatorios) {
        this.relatorios = relatorios;
    }

    @Override
    public List<ReceitaDeProcedimento> receitaPorProcedimento(LocalDate de, LocalDate ate) {
        return relatorios.receitaPorProcedimento(de, ate).stream().map(l -> new ReceitaDeProcedimento(l.nome(), l
                .total())).toList();
    }
}
