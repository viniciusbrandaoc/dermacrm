package br.com.dermacrm.lgpd.controller;

import br.com.dermacrm.compartilhado.web.Pagina;
import br.com.dermacrm.lgpd.controller.LgpdDtos.*;
import br.com.dermacrm.lgpd.domain.PedidoDoTitular;
import br.com.dermacrm.lgpd.service.ExportacaoDoTitularService;
import br.com.dermacrm.lgpd.service.PedidosDoTitularService;
import br.com.dermacrm.lgpd.service.RelatorioDpoService;
import br.com.dermacrm.lgpd.service.RelatorioDpoService.Acesso;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Direitos do titular. Exportar dados: só dermatologia (o dado exportado inclui prontuário e CPF
 * decifrado, e o administrador não acessa conteúdo clínico).
 * Pedidos de correção: lê quem lê paciente, registra e atende quem edita paciente. Relatório do DPO: administrador.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "LGPD")
public class LgpdController {

    private final ExportacaoDoTitularService exportacao;
    private final PedidosDoTitularService pedidos;
    private final RelatorioDpoService relatorio;

    LgpdController(ExportacaoDoTitularService exportacao, PedidosDoTitularService pedidos,
            RelatorioDpoService relatorio) {
        this.exportacao = exportacao;
        this.pedidos = pedidos;
        this.relatorio = relatorio;
    }

    @GetMapping("/pacientes/{pacienteId}/exportacao")
    @PreAuthorize("hasAuthority('LGPD_EXPORTAR')")
    @Operation(summary = "Baixa em JSON todos os dados do titular (sem arquivos binários) e grava log_acesso")
    public ResponseEntity<Map<String, Object>> exportarDadosDoTitular(@PathVariable UUID pacienteId) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("dados-do-titular-"
                        + pacienteId + ".json").build().toString())
                .body(exportacao.exportar(pacienteId));
    }

    @GetMapping("/pacientes/{pacienteId}/pedidos-do-titular")
    @PreAuthorize("hasAuthority('PACIENTE_LER')")
    @Operation(summary = "Pedidos de correção cadastral do titular")
    public List<PedidoDto> listarPedidosDoTitular(@PathVariable UUID pacienteId) {
        return pedidos.doPaciente(pacienteId).stream().map(this::dto).toList();
    }

    @PostMapping("/pacientes/{pacienteId}/pedidos-do-titular")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra o pedido de correção feito pelo titular")
    public PedidoDto registrarPedidoDoTitular(@PathVariable UUID pacienteId, @Valid @RequestBody PedidoRequest r) {
        return dto(pedidos.registrar(pacienteId, r.campo(), r.valorPedido()));
    }

    @PostMapping("/pacientes/{pacienteId}/pedidos-do-titular/{pedidoId}/atendimento")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @Operation(summary = "Marca o pedido como atendido (a mudança já foi feita na edição do paciente)")
    public PedidoDto atenderPedidoDoTitular(@PathVariable UUID pacienteId, @PathVariable UUID pedidoId) {
        return dto(pedidos.atender(pacienteId, pedidoId));
    }

    @PostMapping("/pacientes/{pacienteId}/pedidos-do-titular/{pedidoId}/recusa")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @Operation(summary = "Recusa o pedido, com motivo")
    public PedidoDto recusarPedidoDoTitular(@PathVariable UUID pacienteId, @PathVariable UUID pedidoId,
            @Valid @RequestBody RecusaRequest r) {
        return dto(pedidos.recusar(pacienteId, pedidoId, r.motivo()));
    }

    @GetMapping("/lgpd/relatorio-dpo")
    @PreAuthorize("hasAuthority('AUDITORIA_LER')")
    @Operation(summary = "Quem acessou o prontuário, por paciente e período (padrão: últimos 30 dias)")
    public Pagina<Acesso> relatorioDoDpo(@RequestParam(required = false) UUID pacienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return relatorio.acessos(pacienteId, de, ate, pagina, tamanho);
    }

    private PedidoDto dto(PedidoDoTitular p) {
        return PedidoDto.de(p, pedidos.valorParaExibir(p));
    }
}
