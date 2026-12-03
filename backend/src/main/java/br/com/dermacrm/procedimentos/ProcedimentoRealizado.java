package br.com.dermacrm.procedimentos;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Publicado pelo Outbox quando um agendamento de procedimento vira REALIZADO. A fase de
 * relacionamento usa para agendar o retorno e enviar os cuidados. Só identificadores: nenhum dado
 * pessoal ou clínico no evento.
 */
@Externalized("dermacrm.eventos::procedimentos.procedimento.realizado")
public record ProcedimentoRealizado(UUID agendamentoId, UUID clinicaId, UUID pacienteId, UUID profissionalId,
        UUID procedimentoId, UUID pacoteId, Instant realizadoEm) {
}
