package br.com.dermacrm.compartilhado.seguranca;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Lista de tokens de acesso revogados (logout), no Redis até o token expirar (seção 6.1). */
@Component
public class RevogacaoDeTokens {

    private static final String PREFIXO = "jwt:revogado:";
    private static final String PREFIXO_USUARIO = "jwt:usuario-revogado:";
    private final StringRedisTemplate redis;
    private final Duration duracaoAcesso;

    RevogacaoDeTokens(StringRedisTemplate redis, PropriedadesDeSeguranca props) {
        this.redis = redis;
        this.duracaoAcesso = props.duracaoAcesso();
    }

    /**
     * Invalida na hora todo token de acesso já emitido para o usuário (desativação, troca de perfil,
     * redefinição do segundo fator). Vale até o mais novo deles expirar.
     */
    public void revogarUsuario(UUID usuarioId) {
        redis.opsForValue().set(PREFIXO_USUARIO + usuarioId, String.valueOf(Instant.now().getEpochSecond()),
                duracaoAcesso);
    }

    public boolean usuarioRevogadoDepoisDe(String usuarioId, Instant emitidoEm) {
        String valor = redis.opsForValue().get(PREFIXO_USUARIO + usuarioId);
        return valor != null && emitidoEm != null && emitidoEm.getEpochSecond() <= Long.parseLong(valor);
    }

    public void revogar(String jti, Instant expiraEm) {
        Duration restante = Duration.between(Instant.now(), expiraEm);
        if (!restante.isNegative() && !restante.isZero()) {
            redis.opsForValue().set(PREFIXO + jti, "1", restante);
        }
    }

    public boolean revogado(String jti) {
        return Boolean.TRUE.equals(redis.hasKey(PREFIXO + jti));
    }
}
