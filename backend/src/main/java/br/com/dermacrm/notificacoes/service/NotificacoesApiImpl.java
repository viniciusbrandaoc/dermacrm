package br.com.dermacrm.notificacoes.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.notificacoes.NotificacoesApi;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class NotificacoesApiImpl implements NotificacoesApi {

    private final MensagemRepository mensagens;

    NotificacoesApiImpl(MensagemRepository mensagens) {
        this.mensagens = mensagens;
    }

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        var linhas = mensagens.doPaciente(pacienteId).stream().map(m -> LinhaDeExportacao.de("id", m.getId(), "canal",
                m.getCanal(), "tipo", m.getTipo(), "status", m.getStatus(), "conteudo", m.getConteudo(), "resposta", m
                        .getResposta(),
                "enviadaEm", m.getCriadoEm())).toList();
        return Map.of("mensagens", linhas);
    }
}
