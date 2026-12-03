package br.com.dermacrm.prontuario.controller;

import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.prontuario.service.ArquivosOrfaosService;
import br.com.dermacrm.prontuario.service.ArquivosOrfaosService.Orfao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Arquivos do bucket sem registro no banco: o administrador vê a lista e só apaga com confirmação. */
@RestController
@RequestMapping("/api/v1/lgpd/arquivos-orfaos")
@Tag(name = "LGPD")
public class ArquivosOrfaosController {

    public record RemocaoRequest(@NotEmpty @Size(max = 500) List<String> chaves, boolean confirmo) {
    }

    public record RemocaoDto(int removidos) {
    }

    private final ArquivosOrfaosService orfaos;

    ArquivosOrfaosController(ArquivosOrfaosService orfaos) {
        this.orfaos = orfaos;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LGPD_ADMINISTRAR')")
    @Operation(summary = "Lista os arquivos do bucket sem registro no banco (não apaga nada)")
    public List<Orfao> listarArquivosOrfaos() {
        return orfaos.listar();
    }

    @PostMapping("/remocao")
    @PreAuthorize("hasAuthority('LGPD_ADMINISTRAR')")
    @Operation(summary = "Apaga os arquivos órfãos escolhidos; exige confirmo=true e grava auditoria")
    public RemocaoDto removerArquivosOrfaos(@Valid @RequestBody RemocaoRequest pedido) {
        if (!pedido.confirmo()) {
            throw new Erros.RegraViolada("confirmacao-obrigatoria", "Confirme explicitamente a remoção.");
        }
        return new RemocaoDto(orfaos.remover(pedido.chaves(), Instant.now()));
    }
}
