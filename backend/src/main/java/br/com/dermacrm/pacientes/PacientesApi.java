package br.com.dermacrm.pacientes;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** API pública do módulo de pacientes para os outros módulos (agenda, prontuário, CRM). */
public interface PacientesApi {

    record PacienteResumo(UUID id, String nome, String telefone, boolean ativo) {
    }

    /** O que o prontuário mostra no cabeçalho: identificação e os dados clínicos do cadastro. */
    record DadosClinicos(UUID id, String nome, java.time.LocalDate dataNascimento, String sexo, String fototipo,
            String alergias, String convenio, boolean ativo) {
    }

    Optional<PacienteResumo> resumo(UUID id);

    Optional<DadosClinicos> dadosClinicos(UUID id);

    Map<UUID, PacienteResumo> resumos(Collection<UUID> ids);

    /** Pacientes ativos da clínica atual, em ordem de nome (seed e listas curtas). */
    List<PacienteResumo> ativos(int limite);
}
