package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.agenda.AgendamentoCancelado;
import br.com.dermacrm.agenda.AgendamentoCriado;
import br.com.dermacrm.agenda.LembreteDevido;
import br.com.dermacrm.relacionamento.LeadCriado;
import br.com.dermacrm.relacionamento.RetornoDevido;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Consumidores dos eventos de domínio. O {@code @ApplicationModuleListener} só é chamado depois que
 * quem publicou confirmou a transação, e o registro de publicações do Modulith reentrega o evento se
 * a aplicação cair no meio. Reentrega é segura porque {@link NotificacoesService} é idempotente.
 */
@Component
class OuvintesDeEventos {

    private final NotificacoesService notificacoes;

    OuvintesDeEventos(NotificacoesService notificacoes) {
        this.notificacoes = notificacoes;
    }

    @ApplicationModuleListener
    void aoCriarAgendamento(AgendamentoCriado e) {
        notificacoes.aoCriarAgendamento(e);
    }

    @ApplicationModuleListener
    void aoDevidoLembrete(LembreteDevido e) {
        notificacoes.aoDevidoLembrete(e);
    }

    @ApplicationModuleListener
    void aoCancelarAgendamento(AgendamentoCancelado e) {
        notificacoes.aoCancelarAgendamento(e);
    }

    @ApplicationModuleListener
    void aoCriarLead(LeadCriado e) {
        notificacoes.aoCriarLead(e);
    }

    @ApplicationModuleListener
    void aoDevidoRetorno(RetornoDevido e) {
        notificacoes.aoDevidoRetorno(e);
    }
}
