package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada.Canal;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada.Tipo;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Algumas mensagens fictícias para a tela de Mensagens da demonstração: avisos de lead e mensagens
 * de pacientes do seed, uma delas com falha. As mensagens geradas ao agendar na tela é que trazem os botões de simular resposta.
 */
@Component
@Profile("demo")
@Order(60)
class SeedDemoNotificacoes implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoNotificacoes.class);
    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final OperacaoDeSistema sistema;
    private final MensagemRepository mensagens;
    private final PacientesApi pacientes;

    SeedDemoNotificacoes(OperacaoDeSistema sistema, MensagemRepository mensagens, PacientesApi pacientes) {
        this.sistema = sistema;
        this.mensagens = mensagens;
        this.pacientes = pacientes;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            if (mensagens.count() > 0) {
                return null;
            }
            var ativos = pacientes.ativos(3);
            mensagens.save(registro(Canal.SISTEMA, Tipo.AVISO_LEAD, "Recepção",
                    "Novo lead: Carolina Mendes (origem INSTAGRAM), interesse em Limpeza de pele. Entre em contato.",
                    null, 1, null));
            for (int i = 0; i < ativos.size(); i++) {
                var p = ativos.get(i);
                String primeiro = p.nome().split(" ")[0];
                boolean falha = i == 2;
                mensagens.save(registro(Canal.WHATSAPP, Tipo.LEMBRETE, Mascara.telefone(p.telefone()), "Olá, "
                        + primeiro + "! Lembrete: seu atendimento é amanhã. Responda SIM para confirmar.", p.id(),
                        falha ? 3 : 1, falha ? "ConnectException" : null));
            }
            log.info("Seed de demonstração: {} mensagens fictícias", mensagens.count());
            return null;
        });
    }

    private MensagemEnviada registro(Canal canal, Tipo tipo, String destino, String conteudo, UUID pacienteId,
            int tentativas, String erro) {
        MensagemEnviada m = new MensagemEnviada(canal, tipo, destino, conteudo, pacienteId, null, tentativas, erro);
        m.paraClinica(CLINICA_DEMO);
        return m;
    }
}
