package br.com.dermacrm.pacientes;

import java.time.LocalDate;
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

    /** Como falar com o paciente: usado pelas notificações. */
    record Contato(UUID id, String nome, String telefone, String email) {
    }

    record Aniversariante(UUID id, String nome, LocalDate dataNascimento) {
    }

    /** Dados mínimos para cadastrar um paciente a partir de um lead; o resto se completa depois. */
    enum Sexo {
        FEMININO, MASCULINO, OUTRO, NAO_INFORMADO
    }

    record NovoPaciente(String nome, LocalDate dataNascimento, Sexo sexo, String telefone, String email) {
    }

    Optional<PacienteResumo> resumo(UUID id);

    Optional<Contato> contato(UUID id);

    /** Paciente ativo na clínica atual e com consentimento LGPD: só então a clínica pode mandar mensagem. */
    boolean aceitaContato(UUID id);

    /** Pacientes ativos da clínica atual que fazem aniversário no mês (1 a 12), por dia. */
    List<Aniversariante> aniversariantes(int mes);

    /** Cadastra o paciente na clínica atual. Erro de dado vira {@code Erros.RegraViolada}. */
    PacienteResumo cadastrar(NovoPaciente novo);

    Optional<DadosClinicos> dadosClinicos(UUID id);

    Map<UUID, PacienteResumo> resumos(Collection<UUID> ids);

    /** Pacientes ativos da clínica atual, em ordem de nome (seed e listas curtas). */
    List<PacienteResumo> ativos(int limite);

    /**
     * Exportação dos dados do titular (LGPD art. 18): seções nomeadas com as linhas do paciente na clínica atual,
     * sem arquivos binários.
     */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
