package br.com.dermacrm.agenda;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Evento de domínio publicado pelo Outbox (registro do Spring Modulith) e enviado ao RabbitMQ: um
 * atendimento está a {@code antecedenciaHoras} de acontecer. As notificações (fase 5) consomem este
 * evento. Só identificadores e horário: nenhum dado pessoal ou clínico no evento.
 */
@Externalized("dermacrm.eventos::agenda.lembrete.devido")
public record LembreteDevido(UUID agendamentoId, UUID clinicaId, UUID pacienteId, UUID profissionalId, Instant inicio,
        int antecedenciaHoras) {
}
