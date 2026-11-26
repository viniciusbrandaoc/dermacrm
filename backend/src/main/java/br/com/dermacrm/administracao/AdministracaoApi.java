package br.com.dermacrm.administracao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** API pública da administração: profissionais, salas e equipamentos para a agenda e outros módulos. */
public interface AdministracaoApi {

    /** Profissional de saúde: usuário ativo com perfil de dermatologista ou enfermagem. */
    record Profissional(UUID id, String nome, String especialidade) {
    }

    record Recurso(UUID id, UUID unidadeId, String nome, String tipo, boolean ativo) {
    }

    List<Profissional> profissionais();

    Optional<Profissional> profissional(UUID id);

    List<Recurso> salas();

    List<Recurso> equipamentos();

    Optional<Recurso> sala(UUID id);

    Optional<Recurso> equipamento(UUID id);
}
