package br.com.dermacrm.agenda.controller;

import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AgendaDtos {

    private AgendaDtos() {
    }

    public record NovoAgendamentoRequest(@NotNull UUID pacienteId, @NotNull UUID profissionalId,
            @NotNull UUID salaId, UUID equipamentoId, @NotNull TipoAgendamento tipo, @NotNull Instant inicio,
            @NotNull Instant fim, @Size(max = 1000) String observacoes) {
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
            Instant inicio, Instant fim, String observacoes, String motivoCancelamento) {
    }

    public record ItemDto(UUID id, String nome, String detalhe) {
    }

    public record RecursosDaAgendaDto(List<ItemDto> profissionais, List<ItemDto> salas, List<ItemDto> equipamentos) {
    }
}
