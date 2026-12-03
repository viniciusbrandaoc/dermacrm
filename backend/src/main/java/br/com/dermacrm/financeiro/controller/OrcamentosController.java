package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.controller.FinanceiroDtos.*;
import br.com.dermacrm.financeiro.domain.StatusOrcamento;
import br.com.dermacrm.financeiro.service.OrcamentosService;
import br.com.dermacrm.financeiro.service.OrcamentosService.ArquivoPdf;
import br.com.dermacrm.financeiro.service.OrcamentosService.ItemDados;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@Tag(name = "Orçamentos")
public class OrcamentosController {

    private final OrcamentosService orcamentos;

    OrcamentosController(OrcamentosService orcamentos) {
        this.orcamentos = orcamentos;
    }

    @GetMapping("/orcamentos")
    @PreAuthorize("hasAuthority('ORCAMENTO_LER')")
    @Operation(summary = "Orçamentos da clínica, do mais recente ao mais antigo (filtra por paciente e status)")
    public List<OrcamentoDto> listarOrcamentos(@RequestParam(required = false) UUID pacienteId,
            @RequestParam(required = false) StatusOrcamento status) {
        return orcamentos.listar(pacienteId, status).stream().map(OrcamentoDto::de).toList();
    }

    @GetMapping("/orcamentos/{id}")
    @PreAuthorize("hasAuthority('ORCAMENTO_LER')")
    @Operation(summary = "Detalhe do orçamento com os itens")
    public OrcamentoDto buscarOrcamento(@PathVariable UUID id) {
        return OrcamentoDto.de(orcamentos.buscar(id));
    }

    @GetMapping(path = "/orcamentos/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('ORCAMENTO_LER')")
    @Operation(summary = "Baixa o orçamento em PDF, gerado na hora")
    public ResponseEntity<byte[]> baixarOrcamento(@PathVariable UUID id) {
        ArquivoPdf a = orcamentos.pdf(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore()).header(
                HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(a.nome()).build()
                        .toString())
                .body(a.conteudo());
    }

    @PostMapping("/orcamentos")
    @PreAuthorize("hasAuthority('ORCAMENTO_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um orçamento em rascunho")
    public OrcamentoDto criarOrcamento(@Valid @RequestBody OrcamentoRequest r) {
        return OrcamentoDto.de(orcamentos.criar(r.pacienteId(), r.dados(), itens(r)));
    }

    @PutMapping("/orcamentos/{id}")
    @PreAuthorize("hasAuthority('ORCAMENTO_EDITAR')")
    @Operation(summary = "Altera o rascunho (o paciente não muda); 422 se já foi enviado")
    public OrcamentoDto atualizarOrcamento(@PathVariable UUID id, @Valid @RequestBody OrcamentoRequest r) {
        return OrcamentoDto.de(orcamentos.atualizar(id, r.dados(), itens(r)));
    }

    @DeleteMapping("/orcamentos/{id}")
    @PreAuthorize("hasAuthority('ORCAMENTO_EDITAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui o rascunho (exclusão lógica, idempotente); 422 se já foi enviado")
    public void excluirOrcamento(@PathVariable UUID id) {
        orcamentos.excluir(id);
    }

    @PostMapping("/orcamentos/{id}/envio")
    @PreAuthorize("hasAuthority('ORCAMENTO_EDITAR')")
    @Operation(summary = "Envia o rascunho ao paciente (RASCUNHO para ENVIADO)")
    public OrcamentoDto enviarOrcamento(@PathVariable UUID id) {
        return OrcamentoDto.de(orcamentos.enviar(id));
    }

    @PostMapping("/orcamentos/{id}/aprovacao")
    @PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
    @Operation(summary = "Aprova o orçamento enviado; com gerarPacotes vende um pacote por item")
    public OrcamentoDto aprovarOrcamento(@PathVariable UUID id, @RequestBody(required = false) AprovacaoRequest r) {
        return OrcamentoDto.de(orcamentos.aprovar(id, r != null && r.gerarPacotes()));
    }

    @PostMapping("/orcamentos/{id}/recusa")
    @PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
    @Operation(summary = "Recusa o orçamento enviado")
    public OrcamentoDto recusarOrcamento(@PathVariable UUID id) {
        return OrcamentoDto.de(orcamentos.recusar(id));
    }

    @GetMapping("/financeiro/pacientes")
    @PreAuthorize("hasAnyAuthority('ORCAMENTO_EDITAR', 'COBRANCA_CRIAR')")
    @Operation(summary = "Pacientes ativos (só id e nome) para escolher no orçamento e na cobrança")
    public List<PacienteOpcaoDto> listarPacientesParaFinanceiro() {
        return orcamentos.pacientesParaSelecao().stream().map(p -> new PacienteOpcaoDto(p.id(), p.nome())).toList();
    }

    private static List<ItemDados> itens(OrcamentoRequest r) {
        return r.itens().stream().map(i -> new ItemDados(i.procedimentoId(), i.quantidade(), i.precoUnitario()))
                .toList();
    }
}
