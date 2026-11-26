package br.com.dermacrm.compartilhado.auditoria.service;

import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.LogAcesso;
import java.util.UUID;

/** Ponte para o construtor restrito de {@link LogAcesso} (só o serviço de auditoria cria registros). */
class FabricaDeLogAcesso {

    LogAcesso criar(UUID usuarioId, UUID pacienteId, String recurso, UUID recursoId, AcaoDeAcesso acao, String ip,
            String correlacaoId) {
        return LogAcesso.novo(usuarioId, pacienteId, recurso, recursoId, acao, ip, correlacaoId);
    }
}
