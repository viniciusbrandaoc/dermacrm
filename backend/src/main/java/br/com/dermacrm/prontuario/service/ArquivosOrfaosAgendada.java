package br.com.dermacrm.prontuario.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Conferência semanal de arquivos órfãos (domingo, 3h, horário de Brasília). Só avisa no log. */
@Component
public class ArquivosOrfaosAgendada {

    private final ArquivosOrfaosService orfaos;

    ArquivosOrfaosAgendada(ArquivosOrfaosService orfaos) {
        this.orfaos = orfaos;
    }

    @Scheduled(cron = "0 0 3 * * SUN", zone = "America/Sao_Paulo")
    @SchedulerLock(name = "prontuario.arquivos-orfaos", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void executar() {
        orfaos.conferirTodasAsClinicas();
    }
}
