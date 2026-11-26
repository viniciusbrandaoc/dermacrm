package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.controller.Dtos.*;
import br.com.dermacrm.administracao.service.AutenticacaoService;
import br.com.dermacrm.administracao.service.AutenticacaoService.Resultado;
import br.com.dermacrm.administracao.service.UsuarioService;
import br.com.dermacrm.compartilhado.seguranca.PropriedadesDeSeguranca;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login em até dois passos, renovação e saída. O refresh token só existe no cookie HttpOnly,
 * Secure e SameSite=Strict, com caminho restrito a /api/v1/auth.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação")
public class AutenticacaoController {

    static final String COOKIE = "dermacrm_refresh";
    private static final String CAMINHO_COOKIE = "/api/v1/auth";

    private final AutenticacaoService autenticacao;
    private final UsuarioService usuarios;
    private final AdministracaoMapper mapper;
    private final PropriedadesDeSeguranca props;
    private final JwtDecoder decoder;

    AutenticacaoController(AutenticacaoService autenticacao, UsuarioService usuarios, AdministracaoMapper mapper,
            PropriedadesDeSeguranca props, JwtDecoder decoder) {
        this.decoder = decoder;
        this.autenticacao = autenticacao;
        this.usuarios = usuarios;
        this.mapper = mapper;
        this.props = props;
    }

    @PostMapping("/login")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @Operation(summary = "Primeiro passo: email e senha")
    public ResponseEntity<LoginResponse> entrar(@Valid @RequestBody LoginRequest req) {
        return responder(autenticacao.entrar(req.email(), req.senha()));
    }

    @PostMapping("/totp")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @Operation(summary = "Segundo passo: código do app autenticador (também conclui a configuração)")
    public ResponseEntity<LoginResponse> confirmarTotp(@Valid @RequestBody TotpRequest req) {
        return responder(autenticacao.confirmarTotp(req.desafio(), req.codigo()));
    }

    @PostMapping("/refresh")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @Operation(summary = "Novo token de acesso a partir do cookie de refresh (com rotação)")
    public ResponseEntity<LoginResponse> renovarSessao(@CookieValue(name = COOKIE, required = false) String refresh) {
        return responder(autenticacao.renovar(refresh));
    }

    @PostMapping("/logout")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @Operation(summary = "Encerra a sessão: revoga o refresh e o token de acesso")
    public ResponseEntity<Void> sair(@CookieValue(name = COOKIE, required = false) String refresh,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String autorizacao) {
        Jwt jwt = tokenValido(autorizacao);
        autenticacao.sair(refresh, jwt == null ? null : jwt.getId(), jwt == null ? null : jwt.getExpiresAt());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @PostMapping("/senha/esqueci")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Envia link de redefinição (resposta igual exista ou não o email)")
    public void esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest req) {
        autenticacao.esqueciSenha(req.email());
    }

    @PostMapping("/senha/redefinir")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Define a senha por link de convite ou de recuperação")
    public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest req) {
        autenticacao.redefinirSenha(req.token(), req.novaSenha());
    }

    @GetMapping("/eu")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Usuário logado, perfis e permissões")
    public UsuarioLogadoDto usuarioLogado() {
        return mapper.usuarioLogado(autenticacao.usuarioLogado(usuarios.atual()));
    }

    /** No logout, um token vencido ou inválido não impede encerrar a sessão do refresh. */
    private Jwt tokenValido(String autorizacao) {
        if (autorizacao == null || !autorizacao.startsWith("Bearer ")) {
            return null;
        }
        try {
            return decoder.decode(autorizacao.substring(7));
        } catch (JwtException e) {
            return null;
        }
    }

    private ResponseEntity<LoginResponse> responder(Resultado r) {
        var corpo = new LoginResponse(r.etapa().name(), r.desafio(), r.otpauthUri(), r.segredoTotp(),
                r.acesso() == null ? null : r.acesso().valor(), r.acesso() == null ? null : r.acesso().expiraEm(),
                r.usuario() == null ? null : mapper.usuarioLogado(r.usuario()));
        var resposta = ResponseEntity.ok();
        if (r.refresh() != null) {
            resposta.header(HttpHeaders.SET_COOKIE, cookie(r.refresh(), props.duracaoRefresh()));
        }
        return resposta.header(HttpHeaders.CACHE_CONTROL, "no-store").body(corpo);
    }

    private String cookie(String valor, Duration duracao) {
        return ResponseCookie.from(COOKIE, valor)
                .httpOnly(true)
                .secure(props.cookieSeguro())
                .sameSite("Strict")
                .path(CAMINHO_COOKIE)
                .maxAge(duracao)
                .build()
                .toString();
    }
}
