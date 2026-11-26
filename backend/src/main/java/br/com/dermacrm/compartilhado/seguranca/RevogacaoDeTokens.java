package br.com.dermacrm.compartilhado.seguranca;

import java.time.Duration;
import java.time.Instant;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Lista de tokens de acesso revogados (logout), no Redis até o token expirar (seção 6.1). */
@Component
public class RevogacaoDeTokens {

    private static final String PREFIXO = "jwt:revogado:";
    private final StringRedisTemplate redis;

    RevogacaoDeTokens(StringRedisTemplate redis) {
        this.redis = redis;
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
