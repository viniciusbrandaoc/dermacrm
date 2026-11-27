package br.com.dermacrm.compartilhado.seguranca;

import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Roda um bloco com acesso a todas as clínicas (ou como uma clínica específica) numa transação
 * nova. Use só para o que é do sistema: login, email único entre clínicas, seed, tarefas agendadas.
 */
@Component
public class OperacaoDeSistema {

    private final TransactionTemplate transacao;

    OperacaoDeSistema(PlatformTransactionManager tm) {
        this.transacao = new TransactionTemplate(tm);
        this.transacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public <T> T comoSistema(Supplier<T> bloco) {
        return ContextoDeTenant.comoSistema(() -> transacao.execute(s -> bloco.get()));
    }

    public <T> T comoClinica(UUID clinicaId, Supplier<T> bloco) {
        return ContextoDeTenant.comoClinica(clinicaId, () -> transacao.execute(s -> bloco.get()));
    }
}
