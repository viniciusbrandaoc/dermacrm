package br.com.dermacrm.agenda.controller;

import br.com.dermacrm.agenda.domain.PeriodoPreferido;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.StatusListaEspera;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AgendaDtos {

    private AgendaDtos() {
    }

    public record NovoAgendamentoRequest(@NotNull UUID pacienteId, @NotNull UUID profissionalId,
            @NotNull UUID salaId, UUID equipamentoId, @NotNull TipoAgendamento tipo, @NotNull Instant inicio,
            @NotNull Instant fim, @Size(max = 1000) String observacoes, UUID procedimentoId, UUID pacoteId) {
    }

    public record AlterarAgendamentoRequest(@NotNull Long versao, @NotNull UUID profissionalId, @NotNull UUID salaId,
            UUID equipamentoId, @NotNull TipoAgendamento tipo, @NotNull Instant inicio, @NotNull Instant fim,
            @Size(max = 1000) String observacoes) {
    }

    public record MudarStatusRequest(@NotNull StatusAgendamento status, @Size(max = 500) String motivo) {
    }

    public record AgendamentoDto(UUID id, long versao, UUID pacienteId, String pacienteNome, String pacienteTelefone,
            UUID profissionalId, String profissionalNome, UUID salaId, String salaNome, UUID equipamentoId,
            String equipamentoNome, TipoAgendamento tipo, StatusAgendamento status, List<StatusAgendamento> proximos,
            Instant inicio, Instant fim, String observacoes, String motivoCancelamento, UUID procedimentoId,
            UUID pacoteId) {
    }

    public record ItemDto(UUID id, String nome, String detalhe) {
    }

    public record RecursosDaAgendaDto(List<ItemDto> profissionais, List<ItemDto> salas, List<ItemDto> equipamentos) {
    }

    public record NovaEntradaListaEsperaRequest(@NotNull UUID pacienteId, UUID profissionalId,
            @NotNull PeriodoPreferido periodo, @NotNull LocalDate aPartirDe, @Size(max = 500) String observacao) {
    }

    /** Entrada da lista de espera, também usada para os candidatos a um horário. */
    public record EntradaListaEsperaDto(UUID id, UUID pacienteId, String pacienteNome, String pacienteTelefone,
            UUID profissionalId, String profissionalNome, PeriodoPreferido periodo, LocalDate aPartirDe,
            String observacao, StatusListaEspera status, Instant criadoEm) {
    }

    /** Um item do histórico de agenda do paciente: sem observações livres nem dado clínico. */
    public record HistoricoAgendaItemDto(UUID agendamentoId, TipoAgendamento tipo, StatusAgendamento status,
            Instant inicio, Instant fim, UUID profissionalId, String profissionalNome, String motivoCancelamento) {
    }
}
