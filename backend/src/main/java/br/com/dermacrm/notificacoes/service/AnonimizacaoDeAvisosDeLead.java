package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * LGPD: o aviso de lead novo não leva mais o nome, mas os antigos podem levar. Todo dia, depois da anonimização
 * dos leads, troca o conteúdo dos avisos com mais de 2 anos. Clínica por clínica; o log só leva totais.
 */
@Service
public class AnonimizacaoDeAvisosDeLead {

    private static final Logger log = LoggerFactory.getLogger(AnonimizacaoDeAvisosDeLead.class);
    static final int ANOS_DE_RETENCAO = 2;

    private final OperacaoDeSistema sistema;
    private final MensagemRepository mensagens;
    private final AdministracaoApi administracao;

    AnonimizacaoDeAvisosDeLead(OperacaoDeSistema sistema, MensagemRepository mensagens,
            AdministracaoApi administracao) {
        this.sistema = sistema;
        this.mensagens = mensagens;
        this.administracao = administracao;
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "America/Sao_Paulo")
    @SchedulerLock(name = "notificacoes.anonimizar-avisos-de-lead", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void executar() {
        anonimizarAntigos(Instant.now());
    }

    /** Devolve quantos avisos mudou. Uma clínica com problema não impede as outras. */
    public int anonimizarAntigos(Instant agora) {
        Instant limite = agora.atZone(ZoneId.of("America/Sao_Paulo")).minusYears(ANOS_DE_RETENCAO).toInstant();
        int total = 0;
        for (UUID clinicaId : sistema.comoSistema(administracao::clinicasAtivas)) {
            try {
                int n = sistema.comoClinica(clinicaId, () -> mensagens.anonimizarAvisosDeLead(limite));
                if (n > 0) {
                    log.info("Clínica {}: {} aviso(s) de lead anonimizado(s)", clinicaId, n);
                }
                total += n;
            } catch (RuntimeException e) {
                log.error("Falha ao anonimizar avisos de lead da clínica {}", clinicaId, e);
            }
        }
        return total;
    }
}
