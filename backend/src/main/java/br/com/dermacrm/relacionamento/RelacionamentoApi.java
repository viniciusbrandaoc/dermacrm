package br.com.dermacrm.relacionamento;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** API pública do relacionamento para os outros módulos (notificações). */
public interface RelacionamentoApi {

    record LeadResumo(UUID id, String nome, String origem, String interesse) {
    }

    /** O contato de retorno: quem avisar e o texto curto da regra. */
    record RetornoResumo(UUID id, UUID pacienteId, String mensagem) {
    }

    Optional<RetornoResumo> retorno(UUID id);

    /** O lead da clínica atual, se existir. */
    Optional<LeadResumo> lead(UUID id);

    /** Leads criados em [de, ate) e quantos deles já foram convertidos em paciente (só totais). */
    record ConversaoDeLeads(long criados, long convertidos) {
    }

    ConversaoDeLeads conversaoDeLeads(Instant de, Instant ate);

    /**
     * Exportação dos dados do titular (LGPD art. 18): seções nomeadas com as linhas do paciente na clínica atual,
     * sem arquivos binários.
     */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
