package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.controller.FinanceiroDtos.*;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import br.com.dermacrm.financeiro.service.CobrancasService;
import br.com.dermacrm.financeiro.service.CobrancasService.NovaCobranca;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Cobranças")
public class CobrancasController {

    private final CobrancasService cobrancas;

    CobrancasController(CobrancasService cobrancas) {
        this.cobrancas = cobrancas;
    }

    @GetMapping("/cobrancas")
    @PreAuthorize("hasAuthority('COBRANCA_LER')")
    @Operation(summary = "Cobranças da clínica, da mais recente à mais antiga (filtra por paciente e status)")
    public List<CobrancaDto> listar(@RequestParam(required = false) UUID pacienteId,
            @RequestParam(required = false) StatusCobranca status) {
        return cobrancas.listar(pacienteId, status).stream().map(CobrancaDto::de).toList();
    }

    @GetMapping("/cobrancas/{id}")
    @PreAuthorize("hasAuthority('COBRANCA_LER')")
    @Operation(summary = "Detalhe da cobrança com o link de pagamento")
    public CobrancaDto buscar(@PathVariable UUID id) {
        return CobrancaDto.de(cobrancas.buscar(id));
    }

    @PostMapping("/cobrancas")
    @PreAuthorize("hasAuthority('COBRANCA_CRIAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria a cobrança (Pix, boleto ou cartão) no gateway; nasce PENDENTE")
    public CobrancaDto criar(@Valid @RequestBody CobrancaRequest r) {
        return CobrancaDto.de(cobrancas.criar(new NovaCobranca(r.pacienteId(), r.orcamentoId(), r.procedimentoId(), r
                .profissionalId(), r.descricao(), r.valor(), r.forma(), r.vencimento())));
    }

    @PostMapping("/cobrancas/{id}/cancelamento")
    @PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
    @Operation(summary = "Cancela a cobrança pendente")
    public CobrancaDto cancelar(@PathVariable UUID id) {
        return CobrancaDto.de(cobrancas.cancelar(id));
    }
}
