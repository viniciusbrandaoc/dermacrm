package br.com.dermacrm.compartilhado.auditoria;

import java.util.UUID;

/**
 * Grava em log_acesso quem leu ou alterou dado clínico. Toda leitura de prontuário chama este
 * serviço (regra 1 do CLAUDE.md). Grava em transação própria: o registro fica mesmo em leitura.
 */
public interface RegistroDeAcesso {

    void registrar(String recurso, UUID recursoId, UUID pacienteId, AcaoDeAcesso acao);
}
