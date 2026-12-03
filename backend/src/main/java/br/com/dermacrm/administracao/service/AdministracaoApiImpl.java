package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.administracao.domain.Clinica;
import br.com.dermacrm.administracao.domain.Equipamento;
import br.com.dermacrm.administracao.domain.ParametroClinica;
import br.com.dermacrm.administracao.domain.ParametroConhecido;
import br.com.dermacrm.administracao.domain.Sala;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.repository.ClinicaRepository;
import br.com.dermacrm.administracao.repository.EquipamentoRepository;
import br.com.dermacrm.administracao.repository.ParametroClinicaRepository;
import br.com.dermacrm.administracao.repository.SalaRepository;
import br.com.dermacrm.administracao.repository.UsuarioRepository;
import br.com.dermacrm.compartilhado.seguranca.ContextoDeTenant;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AdministracaoApiImpl implements AdministracaoApi {

    private final UsuarioRepository usuarios;
    private final SalaRepository salas;
    private final EquipamentoRepository equipamentos;
    private final ClinicaRepository clinicas;
    private final ParametroClinicaRepository parametros;

    AdministracaoApiImpl(UsuarioRepository usuarios, SalaRepository salas, EquipamentoRepository equipamentos,
            ClinicaRepository clinicas, ParametroClinicaRepository parametros) {
        this.usuarios = usuarios;
        this.salas = salas;
        this.equipamentos = equipamentos;
        this.clinicas = clinicas;
        this.parametros = parametros;
    }

    @Override
    public List<Profissional> profissionais() {
        return usuarios.findAllByOrderByNome().stream().filter(AdministracaoApiImpl::ehProfissional).map(
                AdministracaoApiImpl::profissional).toList();
    }

    @Override
    public Optional<Profissional> profissional(UUID id) {
        return usuarios.findById(id).filter(AdministracaoApiImpl::ehProfissional).map(
                AdministracaoApiImpl::profissional);
    }

    @Override
    public Optional<CabecalhoDeDocumento> cabecalhoDeDocumento(UUID profissionalId) {
        return usuarios.findById(profissionalId).flatMap(u -> clinicas.findById(u.getClinicaId()).map(c -> {
            var dados = u.getProfissional();
            return new CabecalhoDeDocumento(c.getNome(), c.getCnpj(), c.getTelefone(), u.getNome(), dados == null
                    ? null
                    : dados.crm(), dados == null ? null : dados.crmUf());
        }));
    }

    @Override
    public List<Recurso> salas() {
        return salas.findAllByOrderByNome().stream().map(AdministracaoApiImpl::recurso).toList();
    }

    @Override
    public List<Recurso> equipamentos() {
        return equipamentos.findAllByOrderByNome().stream().map(AdministracaoApiImpl::recurso).toList();
    }

    @Override
    public Optional<Recurso> sala(UUID id) {
        return salas.findById(id).map(AdministracaoApiImpl::recurso);
    }

    @Override
    public Optional<Recurso> equipamento(UUID id) {
        return equipamentos.findById(id).map(AdministracaoApiImpl::recurso);
    }

    @Override
    public List<UUID> clinicasAtivas() {
        if (!ContextoDeTenant.RAIZ.equals(ContextoDeTenant.atual())) {
            throw new IllegalStateException("Listar clínicas só é permitido em operação de sistema");
        }
        return clinicas.findAll().stream().filter(Clinica::isAtiva).map(Clinica::getId).toList();
    }

    @Override
    public List<Integer> lembretesHoras() {
        ParametroConhecido conhecido = ParametroConhecido.AGENDA_LEMBRETES_HORAS;
        String valor = parametros.findByChave(conhecido.chave()).map(ParametroClinica::getValor).orElse(conhecido
                .padrao());
        return Arrays.stream(valor.split(",")).map(String::trim).map(Integer::parseInt).filter(h -> h > 0).distinct()
                .sorted(Comparator.reverseOrder()).toList();
    }

    private static boolean ehProfissional(Usuario u) {
        return u.isAtivo() && (u.getPerfis().contains(Perfil.DERMATOLOGISTA) || u.getPerfis().contains(
                Perfil.ENFERMAGEM));
    }

    private static Profissional profissional(Usuario u) {
        return new Profissional(u.getId(), u.getNome(), u.getProfissional() == null
                ? null
                : u.getProfissional()
                        .especialidade());
    }

    private static Recurso recurso(Sala s) {
        return new Recurso(s.getId(), s.getUnidadeId(), s.getNome(), s.getTipo().name(), s.isAtiva());
    }

    private static Recurso recurso(Equipamento e) {
        return new Recurso(e.getId(), e.getUnidadeId(), e.getNome(), e.getTipo().name(), e.isAtivo());
    }

    @Override
    public java.util.Map<UUID, String> nomesDeUsuarios(java.util.Collection<UUID> ids) {
        return usuarios.findAllById(ids).stream().collect(java.util.stream.Collectors.toMap(Usuario::getId,
                Usuario::getNome));
    }
}
