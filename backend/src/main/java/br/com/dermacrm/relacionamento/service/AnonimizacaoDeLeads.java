package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * LGPD: lead que não virou paciente em mais de 2 anos perde nome, telefone, email e interesse. Roda clínica por
 * clínica, cada uma na sua transação e com o tenant dela; o log só leva totais, nunca dado do lead.
 */
@Service
public class AnonimizacaoDeLeads {

    private static final Logger log = LoggerFactory.getLogger(AnonimizacaoDeLeads.class);
    static final int ANOS_DE_RETENCAO = 2;

    private final OperacaoDeSistema sistema;
    private final LeadRepository leads;
    private final AdministracaoApi administracao;

    AnonimizacaoDeLeads(OperacaoDeSistema sistema, LeadRepository leads, AdministracaoApi administracao) {
        this.sistema = sistema;
        this.leads = leads;
        this.administracao = administracao;
    }

    /** Devolve quantos leads anonimizou. Uma clínica com problema não impede as outras. */
    public int anonimizarAntigos(Instant agora) {
        Instant limite = agora.atZone(ZoneId.of("America/Sao_Paulo")).minusYears(ANOS_DE_RETENCAO).toInstant();
        int total = 0;
        for (UUID clinicaId : sistema.comoSistema(administracao::clinicasAtivas)) {
            try {
                int n = sistema.comoClinica(clinicaId, () -> {
                    var antigos = leads.paraAnonimizar(limite);
                    antigos.forEach(l -> l.anonimizar(agora));
                    return antigos.size();
                });
                if (n > 0) {
                    log.info("Clínica {}: {} lead(s) anonimizado(s)", clinicaId, n);
                }
                total += n;
            } catch (RuntimeException e) {
                log.error("Falha ao anonimizar leads da clínica {}", clinicaId, e);
            }
        }
        return total;
    }
}
