package br.com.dermacrm.painel.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Contratos do painel. Só agregados: nenhum campo identifica um paciente. */
public final class PainelDtos {

    private PainelDtos() {
    }

    public record PeriodoDto(LocalDate de, LocalDate ate) {
    }

    /** Razão entre dois totais, em percentual (0 a 100, uma casa). Denominador zero dá 0 com os totais visíveis. */
    public record TaxaDto(double percentual, long parte, long total) {
    }

    public record ReceitaPorProcedimentoDto(String procedimento, BigDecimal total) {
    }

    public record AgendamentosNoDiaDto(LocalDate data, long quantidade) {
    }

    /** Indicador sem permissão do perfil vem nulo; a tela esconde o cartão. */
    public record PainelDto(PeriodoDto periodo, UUID unidadeId, TaxaDto ocupacaoDaAgenda, TaxaDto taxaDeFaltas,
            TaxaDto conversaoDeLeads, TaxaDto retencao, List<ReceitaPorProcedimentoDto> receitaPorProcedimento,
            List<AgendamentosNoDiaDto> agendamentosPorDia) {
    }
}
