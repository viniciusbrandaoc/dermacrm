package br.com.dermacrm.pacientes.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.pacientes.domain.Paciente;
import br.com.dermacrm.pacientes.repository.PacienteRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class PacientesApiImpl implements PacientesApi {

    private final PacienteRepository pacientes;
    private final PacienteService servico;

    PacientesApiImpl(PacienteRepository pacientes, PacienteService servico) {
        this.pacientes = pacientes;
        this.servico = servico;
    }

    @Override
    public Optional<PacienteResumo> resumo(UUID id) {
        return pacientes.findById(id).map(PacientesApiImpl::resumo);
    }

    @Override
    public boolean aceitaContato(UUID id) {
        return pacientes.findById(id).map(p -> p.isAtivo() && p.isConsentimentoLgpd()).orElse(false);
    }

    @Override
    public Optional<Contato> contato(UUID id) {
        return pacientes.findById(id).map(p -> new Contato(p.getId(), p.getNomeSocial() != null
                ? p.getNomeSocial()
                : p.getNome(), p.getTelefone(), p.getEmail()));
    }

    @Override
    public List<Aniversariante> aniversariantes(int mes) {
        return pacientes.aniversariantesDoMes(mes).stream().map(p -> new Aniversariante(p.getId(), p
                .getNomeSocial() != null ? p.getNomeSocial() : p.getNome(), p.getDataNascimento())).toList();
    }

    @Override
    @Transactional
    public PacienteResumo cadastrar(NovoPaciente n) {
        var dados = new Paciente.Dados(n.nome(), null, n.dataNascimento(),
                br.com.dermacrm.pacientes.domain.Sexo.valueOf(n.sexo().name()), n.telefone(),
                n
                        .email(),
                null, null, null, null, null, null, null, null, null, null, null, null, false, false,
                true);
        return resumo(servico.criar(dados, null));
    }

    @Override
    public Optional<DadosClinicos> dadosClinicos(UUID id) {
        return pacientes.findById(id).map(p -> new DadosClinicos(p.getId(), p.getNomeSocial() != null
                ? p
                        .getNomeSocial()
                : p.getNome(), p.getDataNascimento(), p.getSexo() == null ? null : p.getSexo().name(),
                p.getFototipo() == null ? null : p.getFototipo().name(), p.getAlergias(), p.getConvenio(), p
                        .isAtivo()));
    }

    @Override
    public Map<UUID, PacienteResumo> resumos(Collection<UUID> ids) {
        return pacientes.findAllById(ids).stream().collect(Collectors.toMap(Paciente::getId, PacientesApiImpl::resumo));
    }

    @Override
    public List<PacienteResumo> ativos(int limite) {
        return pacientes.buscar("", "", "", false, PageRequest.of(0, limite)).map(PacientesApiImpl::resumo).toList();
    }

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        Paciente p = servico.obter(pacienteId);
        var cadastro = LinhaDeExportacao.de("id", p.getId(), "nome", p.getNome(), "nomeSocial", p.getNomeSocial(),
                "dataNascimento", p.getDataNascimento(), "sexo", p.getSexo(), "cpf", servico.cpfDe(p), "telefone", p
                        .getTelefone(),
                "email", p.getEmail(), "cep", p.getCep(), "logradouro", p.getLogradouro(),
                "numero", p.getNumero(), "complemento", p.getComplemento(), "bairro", p.getBairro(), "cidade", p
                        .getCidade(),
                "uf", p.getUf(), "fototipo", p.getFototipo(), "alergias", p.getAlergias(),
                "convenio", p.getConvenio(), "numeroCarteirinha", p.getNumeroCarteirinha(), "observacoes", p
                        .getObservacoes(),
                "ativo", p.isAtivo());
        var consentimentos = List.of(LinhaDeExportacao.de("tipo", "TRATAMENTO_DE_DADOS", "concedido", p
                .isConsentimentoLgpd(), "em", p.getConsentimentoLgpdEm()), LinhaDeExportacao.de("tipo",
                        "USO_DE_IMAGEM", "concedido", p.isConsentimentoImagem(), "em", p.getConsentimentoImagemEm()));
        return Map.of("cadastro", List.of(cadastro), "consentimentos", consentimentos);
    }

    private static PacienteResumo resumo(Paciente p) {
        return new PacienteResumo(p.getId(), p.getNomeSocial() != null ? p.getNomeSocial() : p.getNome(), p
                .getTelefone(), p.isAtivo());
    }
}
