package br.com.dermacrm.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** API pública do financeiro para os outros módulos (painel). */
public interface FinanceiroApi {

    /** Receita de um procedimento no período; {@code nome} é "Sem procedimento" quando não há vínculo. */
    record ReceitaDeProcedimento(String nome, BigDecimal total) {
    }

    /** Cobranças pagas no período (datas inclusivas, fuso da clínica), da maior receita para a menor. */
    List<ReceitaDeProcedimento> receitaPorProcedimento(LocalDate de, LocalDate ate);
}
