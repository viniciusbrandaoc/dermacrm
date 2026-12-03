package br.com.dermacrm.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** API pública do financeiro para os outros módulos (painel). */
public interface FinanceiroApi {

    /** Receita de um procedimento no período; {@code nome} é "Sem procedimento" quando não há vínculo. */
    record ReceitaDeProcedimento(String nome, BigDecimal total) {
    }

    /** Cobranças pagas no período (datas inclusivas, fuso da clínica), da maior receita para a menor. */
    List<ReceitaDeProcedimento> receitaPorProcedimento(LocalDate de, LocalDate ate);

    /**
     * Exportação dos dados do titular (LGPD art. 18): seções nomeadas com as linhas do paciente na clínica atual,
     * sem arquivos binários.
     */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
