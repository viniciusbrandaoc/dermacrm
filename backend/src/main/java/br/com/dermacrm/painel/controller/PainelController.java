package br.com.dermacrm.painel.controller;

import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.painel.controller.PainelDtos.PainelDto;
import br.com.dermacrm.painel.service.PainelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Painel")
public class PainelController {

    private final PainelService painel;

    PainelController(PainelService painel) {
        this.painel = painel;
    }

    @GetMapping("/painel")
    @PreAuthorize("hasAnyAuthority('PAINEL_AGENDA','PAINEL_FALTAS','PAINEL_RETENCAO','PAINEL_CONVERSAO','PAINEL_RECEITA')")
    @Operation(summary = "Indicadores agregados do período (padrão: últimos 30 dias); o que o perfil não vê vem nulo")
    public PainelDto painel(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) UUID unidadeId) {
        return painel.painel(de, ate, unidadeId, UsuarioAtual.obrigatorio().permissoes());
    }
}
