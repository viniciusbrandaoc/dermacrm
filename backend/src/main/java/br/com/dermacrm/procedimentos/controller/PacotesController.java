package br.com.dermacrm.procedimentos.controller;

import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.procedimentos.controller.ProcedimentosDtos.*;
import br.com.dermacrm.procedimentos.domain.AplicacaoProduto;
import br.com.dermacrm.procedimentos.domain.Pacote;
import br.com.dermacrm.procedimentos.domain.Produto;
import br.com.dermacrm.procedimentos.service.AplicacoesDeProdutoService;
import br.com.dermacrm.procedimentos.service.CatalogoService;
import br.com.dermacrm.procedimentos.service.PacotesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Pacotes")
public class PacotesController {

    private final PacotesService pacotes;
    private final AplicacoesDeProdutoService aplicacoes;
    private final CatalogoService catalogo;

    PacotesController(PacotesService pacotes, AplicacoesDeProdutoService aplicacoes,
            CatalogoService catalogo) {
        this.pacotes = pacotes;
        this.aplicacoes = aplicacoes;
        this.catalogo = catalogo;
    }

    @GetMapping("/pacientes/{pacienteId}/pacotes")
    @PreAuthorize("hasAuthority('PACOTE_LER')")
    @Operation(summary = "Pacotes do paciente com saldo e situação, do mais recente ao mais antigo")
    public List<PacoteDto> listarPacotes(@PathVariable UUID pacienteId) {
        return dtos(pacotes.doPaciente(pacienteId));
    }

    @PostMapping("/pacientes/{pacienteId}/pacotes")
    @PreAuthorize("hasAuthority('PACOTE_VENDER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Vende um pacote de sessões ao paciente")
    public PacoteDto venderPacote(@PathVariable UUID pacienteId, @Valid @RequestBody VendaDePacoteRequest r) {
        return dtos(List.of(pacotes.vender(pacienteId, r.procedimentoId(), r.quantidade(), r.valorTotal(), r
                .validade()))).getFirst();
    }

    @PostMapping("/pacotes/{id}/cancelamento")
    @PreAuthorize("hasAuthority('PACOTE_VENDER')")
    @Operation(summary = "Cancela o pacote com motivo (o registro fica, com situação CANCELADO)")
    public PacoteDto cancelarPacote(@PathVariable UUID id, @Valid @RequestBody CancelamentoDePacoteRequest r) {
        return dtos(List.of(pacotes.cancelar(id, UsuarioAtual.obrigatorio().id(), r.motivo()))).getFirst();
    }

    @GetMapping("/pacientes/{pacienteId}/produtos-aplicados")
    @PreAuthorize("hasAuthority('PROCEDIMENTO_REGISTRAR')")
    @Operation(summary = "Produtos aplicados no paciente (grava log de acesso)")
    public List<AplicacaoProdutoDto> listarProdutosAplicados(@PathVariable UUID pacienteId) {
        return aplicacoesDto(aplicacoes.doPaciente(pacienteId));
    }

    @PostMapping("/pacientes/{pacienteId}/produtos-aplicados")
    @PreAuthorize("hasAuthority('PROCEDIMENTO_REGISTRAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra produto, lote, validade e quantidade aplicados")
    public AplicacaoProdutoDto registrarProdutoAplicado(@PathVariable UUID pacienteId,
            @Valid @RequestBody AplicacaoProdutoRequest r) {
        return aplicacoesDto(List.of(aplicacoes.registrar(pacienteId, r.produtoId(), r.lote(), r.validade(), r
                .quantidade(), UsuarioAtual.obrigatorio().id()))).getFirst();
    }

    /** Nomes resolvidos em lote: uma consulta por tipo, não uma por pacote. */
    private List<PacoteDto> dtos(List<Pacote> lista) {
        Map<UUID, String> nomes = catalogo.nomesDeProcedimentos();
        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        return lista.stream().map(p -> new PacoteDto(p.getId(), p.getPacienteId(), p.getProcedimentoId(), nomes.get(p
                .getProcedimentoId()), p.getQuantidade(), p.getSessoesUsadas(), p.saldo(), p.getValorTotal(), p
                        .getValidade(),
                p.status(hoje), p.getPagoEm(), p.getMotivoCancelamento(), p.getCriadoEm())).toList();
    }

    private List<AplicacaoProdutoDto> aplicacoesDto(List<AplicacaoProduto> lista) {
        Map<UUID, Produto> porId = catalogo.produtosPorId();
        return lista.stream().map(a -> {
            Produto p = porId.get(a.getProdutoId());
            return new AplicacaoProdutoDto(a.getId(), a.getProdutoId(), p == null ? null : p.getNome(), p == null
                    ? null
                    : p.getUnidadeMedida(), a.getLote(), a.getValidade(), a.getQuantidade(), a.getAplicadoEm());
        }).toList();
    }
}
