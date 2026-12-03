package br.com.dermacrm.procedimentos;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/** Publicado pelo Outbox quando o paciente assina um termo. Só identificadores, sem o texto nem o nome. */
@Externalized("dermacrm.eventos::procedimentos.termo.assinado")
public record TermoAssinado(UUID termoId, UUID clinicaId, UUID pacienteId, UUID modeloId, Instant assinadoEm) {
}
