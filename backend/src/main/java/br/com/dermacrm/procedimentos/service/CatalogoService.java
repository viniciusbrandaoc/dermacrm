package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.procedimentos.domain.Procedimento;
import br.com.dermacrm.procedimentos.domain.Produto;
import br.com.dermacrm.procedimentos.repository.ProcedimentoRepository;
import br.com.dermacrm.procedimentos.repository.ProdutoRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo de procedimentos e de produtos. Não se apaga: desativa, e o histórico continua apontando. */
@Service
@Transactional
public class CatalogoService {

    private static final UUID NENHUM = new UUID(0, 0);

    private final ProcedimentoRepository procedimentos;
    private final ProdutoRepository produtos;

    CatalogoService(ProcedimentoRepository procedimentos, ProdutoRepository produtos) {
        this.procedimentos = procedimentos;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public List<Procedimento> listarProcedimentos(boolean inativos) {
        return procedimentos.listar(inativos);
    }

    /** Nomes de todos os procedimentos da clínica, inclusive desativados, para telas que mostram histórico. */
    @Transactional(readOnly = true)
    public Map<UUID, String> nomesDeProcedimentos() {
        return procedimentos.findAll().stream().collect(Collectors.toMap(Procedimento::getId, Procedimento::getNome));
    }

    @Transactional(readOnly = true)
    public Map<UUID, Produto> produtosPorId() {
        return produtos.findAll().stream().collect(Collectors.toMap(Produto::getId, Function.identity()));
    }

    public Procedimento criarProcedimento(Procedimento.Dados d) {
        if (procedimentos.nomeEmUso(d.nome().trim(), NENHUM)) {
            throw nomeEmUso("procedimento");
        }
        return procedimentos.save(new Procedimento(d));
    }

    public Procedimento alterarProcedimento(UUID id, Procedimento.Dados d) {
        Procedimento p = procedimentos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Procedimento"));
        if (procedimentos.nomeEmUso(d.nome().trim(), id)) {
            throw nomeEmUso("procedimento");
        }
        p.atualizar(d);
        return p;
    }

    @Transactional(readOnly = true)
    public List<Produto> listarProdutos(boolean inativos) {
        return produtos.listar(inativos);
    }

    public Produto criarProduto(Produto.Dados d) {
        if (produtos.nomeEmUso(d.nome().trim(), NENHUM)) {
            throw nomeEmUso("produto");
        }
        return produtos.save(new Produto(d));
    }

    public Produto alterarProduto(UUID id, Produto.Dados d) {
        Produto p = produtos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Produto"));
        if (produtos.nomeEmUso(d.nome().trim(), id)) {
            throw nomeEmUso("produto");
        }
        p.atualizar(d);
        return p;
    }

    private static Erros.Conflito nomeEmUso(String recurso) {
        return new Erros.Conflito("nome-em-uso", "Já existe um " + recurso + " com este nome.");
    }
}
