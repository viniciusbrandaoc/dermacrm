package br.com.dermacrm.compartilhado.seguranca;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Quem está fazendo a requisição, lido do token já validado. A clínica do usuário vem sempre daqui,
 * nunca do corpo, da query ou do path.
 */
public record UsuarioAtual(UUID id, UUID clinicaId, String email, Set<Perfil> perfis) {

    public static final String CLAIM_CLINICA = "clinica";
    public static final String CLAIM_PERFIS = "perfis";
    public static final String CLAIM_EMAIL = "email";

    public static Optional<UsuarioAtual> talvez() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return Optional.empty();
        }
        return Optional.of(deJwt(jwt));
    }

    /** Usuário autenticado. Lança se não houver (o filtro de segurança já devolveu 401 antes). */
    public static UsuarioAtual obrigatorio() {
        return talvez().orElseThrow(() -> new IllegalStateException("Sem usuário autenticado"));
    }

    public static UsuarioAtual deJwt(Jwt jwt) {
        Set<Perfil> perfis = jwt.getClaimAsStringList(CLAIM_PERFIS).stream()
                .map(Perfil::valueOf)
                .collect(Collectors.toUnmodifiableSet());
        return new UsuarioAtual(UUID.fromString(jwt.getSubject()), UUID.fromString(jwt.getClaimAsString(CLAIM_CLINICA)),
                jwt.getClaimAsString(CLAIM_EMAIL), perfis);
    }

    public Set<Permissao> permissoes() {
        return Permissoes.de(perfis);
    }
}
