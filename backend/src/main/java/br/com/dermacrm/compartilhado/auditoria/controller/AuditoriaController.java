package br.com.dermacrm.compartilhado.auditoria.controller;

import br.com.dermacrm.compartilhado.auditoria.service.ConsultaDeAuditoria;
import br.com.dermacrm.compartilhado.auditoria.service.ConsultaDeAuditoria.RegistroDeAcessoDto;
import br.com.dermacrm.compartilhado.web.Pagina;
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

/** Trilha de acesso para a gestão e o DPO da clínica: só metadados, nunca conteúdo clínico. */
@RestController
@RequestMapping("/api/v1/auditoria")
@Tag(name = "Auditoria")
public class AuditoriaController {

    private final ConsultaDeAuditoria consulta;

    AuditoriaController(ConsultaDeAuditoria consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/acessos")
    @PreAuthorize("hasAuthority('AUDITORIA_LER')")
    @Operation(summary = "Quem acessou dado clínico, quando e de onde")
    public Pagina<RegistroDeAcessoDto> listarAcessos(@RequestParam(required = false) UUID pacienteId,
            @RequestParam(required = false) UUID usuarioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return consulta.acessos(pacienteId, usuarioId, de, ate, pagina, tamanho);
    }
}
