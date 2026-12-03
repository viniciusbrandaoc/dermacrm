package br.com.dermacrm.compartilhado.sistema.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sistema")
@Tag(name = "Sistema")
@SecurityRequirements // público: não exige token
public class SistemaController {

    private static final Logger log = LoggerFactory.getLogger(SistemaController.class);

    private final String versao;
    private final boolean demonstracao;

    public SistemaController(@Value("${dermacrm.versao:dev}") String versao, Environment ambiente) {
        this.versao = versao;
        this.demonstracao = ambiente.acceptsProfiles(Profiles.of("demo", "local"));
    }

    public record InfoSistema(String nome, String versao, boolean demonstracao) {
    }

    @GetMapping("/info")
    @Operation(summary = "Nome e versão da API (público)")
    public InfoSistema info() {
        log.info("Consulta de informações do sistema");
        return new InfoSistema("DermaCRM", versao, demonstracao);
    }
}
