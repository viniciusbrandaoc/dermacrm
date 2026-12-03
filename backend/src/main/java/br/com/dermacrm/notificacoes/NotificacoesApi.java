package br.com.dermacrm.notificacoes;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** API pública das notificações para os outros módulos (exportação LGPD). */
public interface NotificacoesApi {

    /** Mensagens enviadas ao paciente, para a exportação dos dados do titular. */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
