package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.domain.AplicacaoProduto;
import br.com.dermacrm.procedimentos.repository.AplicacaoProdutoRepository;
import br.com.dermacrm.procedimentos.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Produto, lote, validade e quantidade aplicados. É dado clínico: toda leitura e escrita grava log_acesso. */
@Service
@Transactional
public class AplicacoesDeProdutoService {

    private final AplicacaoProdutoRepository aplicacoes;
    private final ProdutoRepository produtos;
    private final PacientesApi pacientes;
    private final RegistroDeAcesso acessos;

    AplicacoesDeProdutoService(AplicacaoProdutoRepository aplicacoes, ProdutoRepository produtos,
            PacientesApi pacientes, RegistroDeAcesso acessos) {
        this.aplicacoes = aplicacoes;
        this.produtos = produtos;
        this.pacientes = pacientes;
        this.acessos = acessos;
    }

    @Transactional(readOnly = true)
    public List<AplicacaoProduto> doPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
        acessos.registrar("aplicacao-produto", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        return aplicacoes.doPaciente(pacienteId);
    }

    public AplicacaoProduto registrar(UUID pacienteId, UUID produtoId, String lote, LocalDate validade,
            BigDecimal quantidade, UUID profissionalId) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        produtos.findById(produtoId).filter(p -> p.isAtivo()).orElseThrow(() -> new Erros.RegraViolada(
                "produto-inexistente", "Produto não encontrado ou desativado."));
        if (validade.isBefore(LocalDate.now(PacotesService.FUSO))) {
            throw new Erros.RegraViolada("produto-vencido", "O lote está vencido e não pode ser aplicado.");
        }
        AplicacaoProduto a = aplicacoes.save(new AplicacaoProduto(pacienteId, produtoId, lote, validade, quantidade,
                profissionalId));
        acessos.registrar("aplicacao-produto", a.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        return a;
    }
}
