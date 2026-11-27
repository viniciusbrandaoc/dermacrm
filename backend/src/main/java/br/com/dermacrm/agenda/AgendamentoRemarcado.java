package br.com.dermacrm.agenda;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Evento de domínio publicado pelo Outbox (registro do Spring Modulith) e enviado ao RabbitMQ.
 * Só identificadores e horário: nenhum dado pessoal ou clínico no evento.
 */
@Externalized("dermacrm.eventos::agenda.agendamento.remarcado")
public record AgendamentoRemarcado(UUID agendamentoId, UUID clinicaId, UUID pacienteId, UUID profissionalId,
        Instant inicio,
        Instant fim) {
}
