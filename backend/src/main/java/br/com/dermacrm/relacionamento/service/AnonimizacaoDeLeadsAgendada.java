package br.com.dermacrm.relacionamento.service;

import java.time.Instant;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Dispara a anonimização de leads antigos todo dia às 2h (Brasília). O ShedLock deixa uma instância só rodar. */
@Component
public class AnonimizacaoDeLeadsAgendada {

    private final AnonimizacaoDeLeads anonimizacao;

    AnonimizacaoDeLeadsAgendada(AnonimizacaoDeLeads anonimizacao) {
        this.anonimizacao = anonimizacao;
    }

    @Scheduled(cron = "0 0 2 * * *", zone = "America/Sao_Paulo")
    @SchedulerLock(name = "relacionamento.anonimizar-leads", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void executar() {
        anonimizacao.anonimizarAntigos(Instant.now());
    }
}
