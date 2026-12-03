package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.agenda.AgendamentoCancelado;
import br.com.dermacrm.agenda.AgendamentoCriado;
import br.com.dermacrm.agenda.LembreteDevido;
import br.com.dermacrm.compartilhado.email.EnviadorDeEmail;
import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.notificacoes.adapter.CanalWhatsApp;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada.Canal;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada.Tipo;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.LeadCriado;
import br.com.dermacrm.relacionamento.RelacionamentoApi;
import br.com.dermacrm.relacionamento.RetornoDevido;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Reage aos eventos de domínio e prepara as mensagens. Cada evento tem uma chave; a tabela
 * {@code evento_processado} garante que entrega repetida do mesmo evento não gere mensagem repetida.
 * Roda sem usuário logado: abre uma transação com o tenant da clínica do evento. O envio tem até
 * {@value #TENTATIVAS} tentativas; se todas falham, a mensagem fica registrada com status FALHA (a
 * "fila morta" da tela de mensagens) e o evento conta como tratado, sem travar os demais.
 */
@Service
public class NotificacoesService {

    static final int TENTATIVAS = 3;
    private static final Logger log = LoggerFactory.getLogger(NotificacoesService.class);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");

    private final OperacaoDeSistema sistema;
    private final MensagemRepository mensagens;
    private final PacientesApi pacientes;
    private final RelacionamentoApi relacionamento;
    private final CanalWhatsApp whatsApp;
    private final EnviadorDeEmail email;
    private final Clock relogio;

    NotificacoesService(OperacaoDeSistema sistema, MensagemRepository mensagens, PacientesApi pacientes,
            RelacionamentoApi relacionamento, CanalWhatsApp whatsApp, EnviadorDeEmail email, Clock relogio) {
        this.sistema = sistema;
        this.mensagens = mensagens;
        this.pacientes = pacientes;
        this.relacionamento = relacionamento;
        this.whatsApp = whatsApp;
        this.email = email;
        this.relogio = relogio;
    }

    public void aoCriarAgendamento(AgendamentoCriado e) {
        processar("agendamento-criado:" + e.agendamentoId(), e.clinicaId(), () -> avisarPaciente(Tipo.CONFIRMACAO, e
                .pacienteId(), e.agendamentoId(),
                "Seu atendimento foi agendado para " + quando(e.inicio())
                        + ". Responda SIM para confirmar ou NÃO para cancelar."));
    }

    public void aoDevidoLembrete(LembreteDevido e) {
        processar("lembrete:" + e.agendamentoId() + ":" + e.antecedenciaHoras() + ":" + e.inicio().toEpochMilli(), e
                .clinicaId(),
                () -> avisarPaciente(Tipo.LEMBRETE, e.pacienteId(), e.agendamentoId(),
                        "Lembrete: seu atendimento é " + quando(e.inicio()) + ". Responda SIM para confirmar."));
    }

    public void aoCancelarAgendamento(AgendamentoCancelado e) {
        processar("agendamento-cancelado:" + e.agendamentoId(), e.clinicaId(), () -> avisarPaciente(
                Tipo.CANCELAMENTO, e.pacienteId(), e.agendamentoId(), "Seu atendimento de " + quando(e.inicio())
                        + " foi cancelado. Fale com a clínica para remarcar."));
    }

    public void aoCriarLead(LeadCriado e) {
        processar("lead-criado:" + e.leadId(), e.clinicaId(), () -> relacionamento.lead(e.leadId()).ifPresent(
                l -> mensagens.save(new MensagemEnviada(Canal.SISTEMA, Tipo.AVISO_LEAD, "Recepção",
                        "Novo lead: " + l.nome() + " (origem " + l.origem() + ")" + ". Entre em contato.",
                        null, null, 1,
                        null))));
    }

    /** WhatsApp (falso na demonstração) com o texto curto da regra; o texto não leva dado clínico. */
    public void aoDevidoRetorno(RetornoDevido e) {
        processar("retorno:" + e.retornoId(), e.clinicaId(), () -> relacionamento.retorno(e.retornoId()).ifPresent(
                r -> avisarPaciente(Tipo.RETORNO, r.pacienteId(), null, r.mensagem())));
    }

    private void processar(String chaveDoEvento, UUID clinicaId, Runnable tratamento) {
        boolean novo = sistema.comoClinica(clinicaId, () -> {
            if (mensagens.registrarEvento(chaveDoEvento, clinicaId, relogio.instant()) == 0) {
                return false;
            }
            tratamento.run();
            return true;
        });
        if (!novo) {
            log.info("Evento {} já tratado, ignorado", chaveDoEvento);
        }
    }

    /** WhatsApp para o telefone do cadastro e, se houver, email. Cada canal vira uma linha. */
    private void avisarPaciente(Tipo tipo, UUID pacienteId, UUID agendamentoId, String texto) {
        var contato = pacientes.contato(pacienteId).orElse(null);
        if (contato == null) {
            log.warn("Paciente do evento não encontrado na clínica; mensagem {} não enviada", tipo);
            return;
        }
        String conteudo = "Olá, " + primeiroNome(contato.nome()) + "! " + texto;
        registrar(Canal.WHATSAPP, tipo, Mascara.telefone(contato.telefone()), conteudo, pacienteId, agendamentoId,
                () -> whatsApp.enviar(contato.telefone(), conteudo));
        if (contato.email() != null) {
            registrar(Canal.EMAIL, tipo, Mascara.email(contato.email()), conteudo, pacienteId, agendamentoId,
                    () -> email.enviar(contato.email(), assunto(tipo), conteudo));
        }
    }

    private void registrar(Canal canal, Tipo tipo, String destino, String conteudo, UUID pacienteId,
            UUID agendamentoId, Runnable envio) {
        int tentativas = 0;
        String erro = null;
        do {
            tentativas++;
            try {
                envio.run();
                erro = null;
            } catch (RuntimeException ex) {
                // Só o tipo da exceção: a mensagem pode trazer telefone ou email do destinatário.
                erro = ex.getClass().getSimpleName();
                log.warn("Falha no envio {} {} (tentativa {} de {}): {}", canal, tipo, tentativas, TENTATIVAS, erro);
            }
        } while (erro != null && tentativas < TENTATIVAS);
        mensagens.save(new MensagemEnviada(canal, tipo, destino, conteudo, pacienteId, agendamentoId, tentativas,
                erro));
    }

    private static String assunto(Tipo tipo) {
        return switch (tipo) {
            case CONFIRMACAO -> "Atendimento agendado";
            case LEMBRETE -> "Lembrete de atendimento";
            case CANCELAMENTO -> "Atendimento cancelado";
            case AVISO_LEAD -> "Novo lead";
            case RETORNO -> "Hora do seu retorno";
        };
    }

    private static String quando(Instant inicio) {
        return DIA_E_HORA.format(inicio.atZone(FUSO));
    }

    private static String primeiroNome(String nome) {
        int espaco = nome.indexOf(' ');
        return espaco < 0 ? nome : nome.substring(0, espaco);
    }
}
