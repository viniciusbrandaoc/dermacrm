package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.administracao.domain.Equipamento;
import br.com.dermacrm.administracao.domain.Sala;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.repository.EquipamentoRepository;
import br.com.dermacrm.administracao.repository.SalaRepository;
import br.com.dermacrm.administracao.repository.UsuarioRepository;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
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

    AdministracaoApiImpl(UsuarioRepository usuarios, SalaRepository salas, EquipamentoRepository equipamentos) {
        this.usuarios = usuarios;
        this.salas = salas;
        this.equipamentos = equipamentos;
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
}
