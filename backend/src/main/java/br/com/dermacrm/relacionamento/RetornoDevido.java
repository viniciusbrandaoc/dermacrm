package br.com.dermacrm.relacionamento;

import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Evento de domínio publicado pelo Outbox: chegou a data do contato de retorno de um paciente. As
 * notificações consomem e montam a mensagem (WhatsApp). Só identificadores: o texto fica no retorno.
 */
@Externalized("dermacrm.eventos::relacionamento.retorno.devido")
public record RetornoDevido(UUID retornoId, UUID clinicaId, UUID pacienteId) {
}
