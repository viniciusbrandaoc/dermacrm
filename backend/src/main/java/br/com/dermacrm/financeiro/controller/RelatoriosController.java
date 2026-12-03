package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.controller.FinanceiroDtos.*;
import br.com.dermacrm.financeiro.service.RelatoriosService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Relatórios financeiros")
public class RelatoriosController {

    private final RelatoriosService relatorios;

    RelatoriosController(RelatoriosService relatorios) {
        this.relatorios = relatorios;
    }

    @GetMapping("/relatorios/faturamento")
    @PreAuthorize("hasAuthority('FINANCEIRO_LER')")
    @Operation(summary = "Faturamento do período: cobranças pagas por dia (padrão: mês corrente)")
    public FaturamentoDto relatorioDeFaturamento(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        var f = relatorios.faturamento(de, ate);
        return new FaturamentoDto(new PeriodoDto(f.periodo().de(), f.periodo().ate()), f.quantidade(), f.total(), f
                .dias().stream().map(d -> new LinhaDeFaturamentoDto(d.data(), d.quantidade(), d.total())).toList());
    }

    @GetMapping("/relatorios/repasse")
    @PreAuthorize("hasAuthority('FINANCEIRO_LER')")
    @Operation(summary = "Repasse por profissional sobre o que foi pago no período")
    public List<LinhaDeRepasseDto> relatorioDeRepasse(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return relatorios.repasse(de, ate).stream().map(RelatoriosController::dto).toList();
    }

    @GetMapping("/relatorios/receita-por-procedimento")
    @PreAuthorize("hasAuthority('FINANCEIRO_LER')")
    @Operation(summary = "Receita por procedimento sobre o que foi pago no período")
    public List<LinhaDeReceitaDto> relatorioDeReceitaPorProcedimento(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return relatorios.receitaPorProcedimento(de, ate).stream().map(l -> new LinhaDeReceitaDto(l.procedimentoId(), l
                .nome(), l.total())).toList();
    }

    @PutMapping("/profissionais/{id}/percentual-repasse")
    @PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
    @Operation(summary = "Define o percentual de repasse do profissional (padrão 40%)")
    public LinhaDeRepasseDto definirPercentualDeRepasse(@PathVariable UUID id,
            @Valid @RequestBody PercentualRequest r) {
        return dto(relatorios.definirPercentual(id, r.percentual()));
    }

    private static LinhaDeRepasseDto dto(RelatoriosService.LinhaDeRepasse l) {
        return new LinhaDeRepasseDto(l.profissionalId(), l.nome(), l.percentual(), l.faturado(), l.repasse());
    }
}
