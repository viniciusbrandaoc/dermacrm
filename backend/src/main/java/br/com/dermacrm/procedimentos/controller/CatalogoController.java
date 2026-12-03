package br.com.dermacrm.procedimentos.controller;

import br.com.dermacrm.procedimentos.controller.ProcedimentosDtos.*;
import br.com.dermacrm.procedimentos.domain.Procedimento;
import br.com.dermacrm.procedimentos.domain.Produto;
import br.com.dermacrm.procedimentos.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Catálogo")
public class CatalogoController {

    private final CatalogoService catalogo;

    CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/procedimentos")
    @PreAuthorize("hasAuthority('CATALOGO_LER')")
    @Operation(summary = "Catálogo de procedimentos (só os ativos, a menos que peça os inativos)")
    public List<ProcedimentoDto> listarProcedimentos(@RequestParam(defaultValue = "false") boolean inativos) {
        return catalogo.listarProcedimentos(inativos).stream().map(CatalogoController::dto).toList();
    }

    @PostMapping("/procedimentos")
    @PreAuthorize("hasAuthority('CATALOGO_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um procedimento no catálogo")
    public ProcedimentoDto criarProcedimento(@Valid @RequestBody ProcedimentoRequest r) {
        return dto(catalogo.criarProcedimento(dados(r)));
    }

    @PutMapping("/procedimentos/{id}")
    @PreAuthorize("hasAuthority('CATALOGO_EDITAR')")
    @Operation(summary = "Altera, desativa (ativo=false) ou reativa um procedimento")
    public ProcedimentoDto alterarProcedimento(@PathVariable UUID id, @Valid @RequestBody ProcedimentoRequest r) {
        return dto(catalogo.alterarProcedimento(id, dados(r)));
    }

    @GetMapping("/produtos")
    @PreAuthorize("hasAuthority('CATALOGO_LER')")
    @Operation(summary = "Produtos aplicáveis (só os ativos, a menos que peça os inativos)")
    public List<ProdutoDto> listarProdutos(@RequestParam(defaultValue = "false") boolean inativos) {
        return catalogo.listarProdutos(inativos).stream().map(CatalogoController::dto).toList();
    }

    @PostMapping("/produtos")
    @PreAuthorize("hasAuthority('CATALOGO_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um produto")
    public ProdutoDto criarProduto(@Valid @RequestBody ProdutoRequest r) {
        return dto(catalogo.criarProduto(dados(r)));
    }

    @PutMapping("/produtos/{id}")
    @PreAuthorize("hasAuthority('CATALOGO_EDITAR')")
    @Operation(summary = "Altera, desativa (ativo=false) ou reativa um produto")
    public ProdutoDto alterarProduto(@PathVariable UUID id, @Valid @RequestBody ProdutoRequest r) {
        return dto(catalogo.alterarProduto(id, dados(r)));
    }

    private static Procedimento.Dados dados(ProcedimentoRequest r) {
        return new Procedimento.Dados(r.nome(), r.categoria(), r.duracaoMinutos(), r.preco(), r
                .intervaloRetornoDias(), r.ativo() == null || r.ativo());
    }

    private static Produto.Dados dados(ProdutoRequest r) {
        return new Produto.Dados(r.nome(), r.fabricante(), r.unidadeMedida(), r.ativo() == null || r.ativo());
    }

    private static ProcedimentoDto dto(Procedimento p) {
        return new ProcedimentoDto(p.getId(), p.getNome(), p.getCategoria(), p.getDuracaoMinutos(), p.getPreco(), p
                .getIntervaloRetornoDias(), p.isAtivo());
    }

    private static ProdutoDto dto(Produto p) {
        return new ProdutoDto(p.getId(), p.getNome(), p.getFabricante(), p.getUnidadeMedida(), p.isAtivo());
    }
}
