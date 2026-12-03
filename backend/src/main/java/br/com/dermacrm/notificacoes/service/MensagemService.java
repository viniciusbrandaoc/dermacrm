package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta das mensagens e a simulação da resposta do paciente (webhook simulado da demonstração). */
@Service
@Transactional
public class MensagemService {

    private static final int LIMITE = 100;

    private final MensagemRepository mensagens;
    private final AgendaApi agenda;

    MensagemService(MensagemRepository mensagens, AgendaApi agenda) {
        this.mensagens = mensagens;
        this.agenda = agenda;
    }

    /** As mais recentes; com {@code status} FALHA, a lista das mensagens que não saíram. */
    @Transactional(readOnly = true)
    public List<MensagemEnviada> listar(MensagemEnviada.Status status) {
        return mensagens.recentes(status, PageRequest.ofSize(LIMITE));
    }

    /**
     * Aplica a resposta ao agendamento pela API da agenda (confirma ou cancela) e a registra na mensagem.
     * Se a agenda recusa (já cancelado, por exemplo), nada é gravado.
     */
    public MensagemEnviada simularResposta(UUID id, MensagemEnviada.Resposta resposta) {
        MensagemEnviada m = mensagens.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Mensagem"));
        if (!m.aceitaResposta()) {
            throw new Erros.RegraViolada("mensagem-sem-resposta",
                    "Só confirmação ou lembrete enviado por WhatsApp, ainda sem resposta, aceita resposta.");
        }
        if (resposta == MensagemEnviada.Resposta.CONFIRMOU) {
            agenda.confirmar(m.getAgendamentoId());
        } else {
            agenda.cancelarPeloPaciente(m.getAgendamentoId());
        }
        m.registrarResposta(resposta);
        return m;
    }
}
