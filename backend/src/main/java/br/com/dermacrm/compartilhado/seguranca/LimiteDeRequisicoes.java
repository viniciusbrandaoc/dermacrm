package br.com.dermacrm.compartilhado.seguranca;

import br.com.dermacrm.compartilhado.web.TratadorDeErros;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.data.redis.autoconfigure.DataRedisConnectionDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Limite de requisições com Bucket4j e Redis (seção 6.4), compartilhado entre instâncias. Mais rígido
 * em login, segundo fator e recuperação de senha, e no webhook de pagamentos (público, por IP); um teto geral por usuário ou IP no resto da API.
 */
@Component
public class LimiteDeRequisicoes extends OncePerRequestFilter implements DisposableBean {

    record Regra(String nome, long capacidade, Duration janela) {
        BucketConfiguration configuracao() {
            return BucketConfiguration.builder()
                    .addLimit(l -> l.capacity(capacidade).refillGreedy(capacidade, janela))
                    .build();
        }
    }

    static final Regra SENHA = new Regra("senha", 5, Duration.ofMinutes(15));
    static final Regra WEBHOOK = new Regra("webhook", 30, Duration.ofMinutes(1));
    static final Regra GERAL = new Regra("api", 300, Duration.ofMinutes(1));

    private final RedisClient cliente;
    private final ProxyManager<byte[]> buckets;
    private final JsonMapper json;
    private final Regra login;

    /**
     * O teto de login é 10 por minuto por IP; só o e2e do CI sobe um valor maior, porque todos os
     * navegadores do Playwright saem do mesmo IP.
     */
    LimiteDeRequisicoes(DataRedisConnectionDetails redis, JsonMapper json,
            @Value("${dermacrm.seguranca.limite-login-por-minuto:10}") long limiteLogin) {
        this.login = new Regra("login", limiteLogin, Duration.ofMinutes(1));
        RedisURI.Builder uri = RedisURI.builder().withHost(redis.getStandalone().getHost()).withPort(redis
                .getStandalone().getPort());
        if (redis.getPassword() != null && !redis.getPassword().isBlank()) {
            uri.withPassword(redis.getPassword().toCharArray());
        }
        this.cliente = RedisClient.create(uri.build());
        this.buckets = Bucket4jLettuce.casBasedBuilder(cliente)
                .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(
                        Duration.ofMinutes(20)))
                .build();
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Regra regra = regraPara(req);
        String quem = regra == GERAL
                ? UsuarioAtual.talvez().map(u -> "u:" + u.id()).orElse("ip:" + req.getRemoteAddr())
                : "ip:" + req.getRemoteAddr();
        byte[] chave = ("limite:" + regra.nome() + ":" + quem).getBytes(StandardCharsets.UTF_8);
        Supplier<BucketConfiguration> config = regra::configuracao;
        var consumo = buckets.builder().build(chave, config).tryConsumeAndReturnRemaining(1);
        if (consumo.isConsumed()) {
            chain.doFilter(req, res);
            return;
        }
        res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setHeader("Retry-After", String.valueOf(Math.max(1, consumo.getNanosToWaitForRefill() / 1_000_000_000)));
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(res.getOutputStream(), TratadorDeErros.problema(HttpStatus.TOO_MANY_REQUESTS,
                "limite-excedido", "Muitas requisições. Aguarde e tente de novo."));
    }

    Regra regraPara(HttpServletRequest req) {
        String uri = req.getRequestURI();
        if (uri.startsWith("/api/v1/auth/senha/")) {
            return SENHA;
        }
        if (uri.equals("/api/v1/webhooks/pagamentos")) {
            return WEBHOOK;
        }
        if (uri.equals("/api/v1/auth/login") || uri.equals("/api/v1/auth/totp")) {
            return login;
        }
        return GERAL;
    }

    @Override
    public void destroy() {
        cliente.shutdown();
    }
}
