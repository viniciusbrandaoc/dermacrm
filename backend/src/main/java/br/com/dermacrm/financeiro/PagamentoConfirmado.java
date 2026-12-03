package br.com.dermacrm.financeiro;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Publicado pelo Outbox quando o webhook do gateway confirma um pagamento. Só identificadores e o
 * valor: nenhum dado pessoal ou clínico no evento.
 */
@Externalized("dermacrm.eventos::financeiro.pagamento.confirmado")
public record PagamentoConfirmado(UUID cobrancaId, UUID clinicaId, UUID pacienteId, UUID orcamentoId,
        BigDecimal valor, Instant pagoEm) {
}
