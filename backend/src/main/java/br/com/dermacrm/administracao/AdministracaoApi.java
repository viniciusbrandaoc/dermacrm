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

    /** Quem assina e onde: cabeçalho de receita e atestado. CRM e UF vêm nulos se não cadastrados. */
    record CabecalhoDeDocumento(String clinicaNome, String clinicaCnpj, String clinicaTelefone,
            String profissionalNome, String crm, String crmUf) {
    }

    List<Profissional> profissionais();

    /** Dados de emissão do profissional na clínica atual. */
    Optional<CabecalhoDeDocumento> cabecalhoDeDocumento(UUID profissionalId);

    Optional<Profissional> profissional(UUID id);

    List<Recurso> salas();

    List<Recurso> equipamentos();

    Optional<Recurso> sala(UUID id);

    Optional<Recurso> equipamento(UUID id);

    /** Ids das clínicas ativas: para tarefas de sistema que rodam clínica por clínica. */
    List<UUID> clinicasAtivas();

    /**
     * Antecedências, em horas, dos lembretes de atendimento da clínica atual (parâmetro
     * {@code agenda.lembretes-horas}), da maior para a menor, sem repetição nem zero.
     */
    List<Integer> lembretesHoras();

    /** Nomes dos usuários da clínica atual pelos ids (relatório do DPO). Id de outra clínica não aparece. */
    java.util.Map<UUID, String> nomesDeUsuarios(java.util.Collection<UUID> ids);
}
