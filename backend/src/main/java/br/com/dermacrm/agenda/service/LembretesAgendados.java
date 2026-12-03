package br.com.dermacrm.agenda.service;

import java.time.Instant;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispara a emissão de lembretes a cada 5 minutos. O ShedLock deixa só uma instância rodar por vez;
 * a unicidade em {@code lembrete_emitido} garante que, mesmo se duas rodarem, o evento sai uma vez.
 */
@Component
public class LembretesAgendados {

    private final LembretesService lembretes;

    LembretesAgendados(LembretesService lembretes) {
        this.lembretes = lembretes;
    }

    @Scheduled(initialDelayString = "PT1M", fixedRateString = "PT5M")
    @SchedulerLock(name = "agenda.lembretes", lockAtMostFor = "PT4M", lockAtLeastFor = "PT30S")
    public void executar() {
        lembretes.emitirDevidos(Instant.now());
    }
}
