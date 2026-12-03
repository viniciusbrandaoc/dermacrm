package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.procedimentos.ProcedimentoRealizado;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Consumidores de eventos de outros módulos. Reentrega é segura: {@link RetornosService} é idempotente. */
@Component
class OuvintesDeProcedimentos {

    private final RetornosService retornos;

    OuvintesDeProcedimentos(RetornosService retornos) {
        this.retornos = retornos;
    }

    @ApplicationModuleListener
    void aoRealizarProcedimento(ProcedimentoRealizado e) {
        retornos.aoRealizarProcedimento(e);
    }
}
