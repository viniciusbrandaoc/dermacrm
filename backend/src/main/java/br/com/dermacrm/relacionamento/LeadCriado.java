package br.com.dermacrm.relacionamento;

import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Evento de domínio publicado pelo Outbox (registro do Spring Modulith) e enviado ao RabbitMQ: um
 * lead novo entrou no funil. Só identificadores: nome e telefone ficam no lead, não no evento.
 */
@Externalized("dermacrm.eventos::relacionamento.lead.criado")
public record LeadCriado(UUID leadId, UUID clinicaId) {
}
