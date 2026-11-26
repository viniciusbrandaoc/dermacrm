package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.domain.Endereco;
import br.com.dermacrm.administracao.domain.Equipamento;
import br.com.dermacrm.administracao.domain.Sala;
import br.com.dermacrm.administracao.domain.TipoEquipamento;
import br.com.dermacrm.administracao.domain.TipoSala;
import br.com.dermacrm.administracao.domain.Unidade;
import br.com.dermacrm.administracao.repository.EquipamentoRepository;
import br.com.dermacrm.administracao.repository.SalaRepository;
import br.com.dermacrm.administracao.repository.UnidadeRepository;
import br.com.dermacrm.compartilhado.web.Erros;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Unidades, salas e equipamentos da clínica. Tudo já filtrado pela clínica do usuário (tenant);
 * id de outra clínica simplesmente não é encontrado.
 */
@Service
@Transactional
public class EstruturaService {

    private final UnidadeRepository unidades;
    private final SalaRepository salas;
    private final EquipamentoRepository equipamentos;

    EstruturaService(UnidadeRepository unidades, SalaRepository salas, EquipamentoRepository equipamentos) {
        this.unidades = unidades;
        this.salas = salas;
        this.equipamentos = equipamentos;
    }

    @Transactional(readOnly = true)
    public List<Unidade> unidades() {
        return unidades.findAllByOrderByNome();
    }

    @Transactional(readOnly = true)
    public Unidade unidade(UUID id) {
        return unidades.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Unidade"));
    }

    public Unidade criarUnidade(String nome, String telefone, Endereco endereco) {
        exigirNomeLivre(nome, new UUID(0, 0));
        return unidades.save(new Unidade(nome, telefone, endereco));
    }

    public Unidade atualizarUnidade(UUID id, String nome, String telefone, Endereco endereco, boolean ativa) {
        Unidade u = unidade(id);
        exigirNomeLivre(nome, id);
        u.atualizar(nome, telefone, endereco, ativa);
        return u;
    }

    @Transactional(readOnly = true)
    public List<Sala> salas(UUID unidadeId) {
        return unidadeId == null ? salas.findAllByOrderByNome() : salas.findByUnidadeIdOrderByNome(unidadeId);
    }

    @Transactional(readOnly = true)
    public Sala sala(UUID id) {
        return salas.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Sala"));
    }

    public Sala criarSala(UUID unidadeId, String nome, TipoSala tipo) {
        exigirUnidade(unidadeId);
        return salas.save(new Sala(unidadeId, nome, tipo));
    }

    public Sala atualizarSala(UUID id, UUID unidadeId, String nome, TipoSala tipo, boolean ativa) {
        Sala s = sala(id);
        exigirUnidade(unidadeId);
        s.atualizar(unidadeId, nome, tipo, ativa);
        return s;
    }

    @Transactional(readOnly = true)
    public List<Equipamento> equipamentos(UUID unidadeId) {
        return unidadeId == null
                ? equipamentos.findAllByOrderByNome()
                : equipamentos.findByUnidadeIdOrderByNome(unidadeId);
    }

    @Transactional(readOnly = true)
    public Equipamento equipamento(UUID id) {
        return equipamentos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Equipamento"));
    }

    public Equipamento criarEquipamento(UUID unidadeId, String nome, TipoEquipamento tipo, String numeroSerie) {
        exigirUnidade(unidadeId);
        return equipamentos.save(new Equipamento(unidadeId, nome, tipo, numeroSerie));
    }

    public Equipamento atualizarEquipamento(UUID id, UUID unidadeId, String nome, TipoEquipamento tipo,
            String numeroSerie, boolean ativo) {
        Equipamento e = equipamento(id);
        exigirUnidade(unidadeId);
        e.atualizar(unidadeId, nome, tipo, numeroSerie, ativo);
        return e;
    }

    private void exigirUnidade(UUID unidadeId) {
        if (unidadeId == null || !unidades.existsById(unidadeId)) {
            throw new Erros.RegraViolada("unidade-inexistente", "Unidade não encontrada nesta clínica.");
        }
    }

    private void exigirNomeLivre(String nome, UUID id) {
        if (unidades.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new Erros.Conflito("nome-em-uso", "Já existe uma unidade com este nome.");
        }
    }
}
