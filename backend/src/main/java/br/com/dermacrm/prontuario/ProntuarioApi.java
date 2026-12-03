package br.com.dermacrm.prontuario;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** API pública do prontuário para os outros módulos (exportação LGPD). */
public interface ProntuarioApi {

    /**
     * Anamnese, evoluções, lesões, metadados das fotos, receitas, atestados e metadados dos laudos do paciente.
     * Nunca devolve os arquivos nem as chaves do bucket. Não grava {@code log_acesso}: quem exporta registra.
     */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
