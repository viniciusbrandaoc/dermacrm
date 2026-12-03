package br.com.dermacrm.relacionamento.service;

import java.time.Instant;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tarefa diária (9h de Brasília) que envia os retornos do dia. O ShedLock deixa só uma instância rodar. */
@Component
public class RetornosAgendados {

    private final RetornosService retornos;

    RetornosAgendados(RetornosService retornos) {
        this.retornos = retornos;
    }

    @Scheduled(cron = "0 0 9 * * *", zone = "America/Sao_Paulo")
    @SchedulerLock(name = "relacionamento.retornos", lockAtMostFor = "PT10M", lockAtLeastFor = "PT30S")
    public void executar() {
        retornos.emitirDevidos(Instant.now());
    }
}
