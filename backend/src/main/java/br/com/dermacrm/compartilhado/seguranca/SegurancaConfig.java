package br.com.dermacrm.compartilhado.seguranca;

import br.com.dermacrm.compartilhado.web.FiltroCorrelacao;
import br.com.dermacrm.compartilhado.web.TratadorDeErros;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Negar por padrão. Só saúde, documentação, informações públicas e as rotas de autenticação ficam
 * abertas; todo o resto exige JWT RS256 válido, não revogado, e cada endpoint declara a permissão.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(PropriedadesDeSeguranca.class)
public class SegurancaConfig {

    private final Environment ambiente;

    SegurancaConfig(Environment ambiente) {
        this.ambiente = ambiente;
    }

    @Bean
    ChavesJwt chavesJwt(PropriedadesDeSeguranca props) {
        return ChavesJwt.de(props);
    }

    @Bean
    JwtEncoder jwtEncoder(ChavesJwt chaves) {
        RSAKey jwk = new RSAKey.Builder(chaves.publica()).privateKey(chaves.privada()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    @Bean
    JwtDecoder jwtDecoder(ChavesJwt chaves, RevogacaoDeTokens revogacao) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(chaves.publica())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        OAuth2TokenValidator<Jwt> naoRevogado = jwt -> jwt.getId() != null && !revogacao.revogado(jwt.getId())
                && !revogacao.usuarioRevogadoDepoisDe(jwt.getSubject(), jwt.getIssuedAt())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token revogado", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(PropriedadesDeSeguranca.EMISSOR), naoRevogado));
        return decoder;
    }

    /** O filtro de limite roda só dentro da cadeia de segurança, depois de identificar o usuário. */
    @Bean
    org.springframework.boot.web.servlet.FilterRegistrationBean<LimiteDeRequisicoes> naoRegistrarLimiteNoServlet(
            LimiteDeRequisicoes limite) {
        var registro = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(limite);
        registro.setEnabled(false);
        return registro;
    }

    /** Permissões calculadas no servidor a partir dos perfis do token. */
    static Collection<GrantedAuthority> autoridades(Jwt jwt) {
        UsuarioAtual u = UsuarioAtual.deJwt(jwt);
        Collection<GrantedAuthority> lista = new ArrayList<>();
        u.permissoes().forEach(p -> lista.add(new SimpleGrantedAuthority(p.name())));
        u.perfis().forEach(p -> lista.add(new SimpleGrantedAuthority("PERFIL_" + p.name())));
        return lista;
    }

    /** CORS por ambiente: só as origens listadas na propriedade; sem lista, nenhuma origem externa. */
    @Bean
    CorsConfigurationSource configuracaoDeCors(PropriedadesDeSeguranca props) {
        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        if (!props.corsOrigens().isEmpty()) {
            CorsConfiguration cors = new CorsConfiguration();
            cors.setAllowedOrigins(props.corsOrigens());
            cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
            cors.setAllowedHeaders(List.of("Authorization", "Content-Type", FiltroCorrelacao.CABECALHO));
            cors.setExposedHeaders(List.of(FiltroCorrelacao.CABECALHO));
            cors.setAllowCredentials(true);
            cors.setMaxAge(Duration.ofHours(1));
            fonte.registerCorsConfiguration("/api/**", cors);
        }
        return fonte;
    }

    /**
     * O Prometheus só é aceito na porta de gestão (separada da porta da API, não publicada pelo ALB).
     * A porta é lida a cada requisição porque, em teste, ela é sorteada depois da subida.
     */
    private boolean naPortaDeGestao(HttpServletRequest req) {
        String porta = ambiente.getProperty("local.management.port");
        return porta != null && req.getLocalPort() == Integer.parseInt(porta);
    }

    @Bean
    SecurityFilterChain cadeiaDeSeguranca(HttpSecurity http, JsonMapper json, LimiteDeRequisicoes limite)
            throws Exception {
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(SegurancaConfig::autoridades);

        // Nas rotas de autenticação o Bearer é ignorado: um token vencido não pode impedir o refresh.
        DefaultBearerTokenResolver padrao = new DefaultBearerTokenResolver();
        BearerTokenResolver resolvedor = req -> req.getRequestURI().startsWith("/api/v1/auth/") && !req
                .getRequestURI().equals("/api/v1/auth/eu") ? null : padrao.resolve(req);

        http.csrf(c -> c.disable()) // API sem sessão; o cookie de refresh é SameSite=Strict e só vale em /api/v1/auth
                .cors(Customizer.withDefaults())
                .headers(h -> h
                        .httpStrictTransportSecurity(
                                hsts -> hsts.maxAgeInSeconds(31_536_000).includeSubDomains(true).requestMatcher(
                                        r -> true)) // atrás do ALB o esquema vem de X-Forwarded-Proto; sempre emitir
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .contentSecurityPolicy(c -> c.policyDirectives("frame-ancestors 'none'")))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html", "/api/v1/sistema/**")
                        .permitAll()
                        .requestMatchers(req -> naPortaDeGestao(req) && req.getRequestURI().startsWith("/actuator/"))
                        .permitAll()
                        .requestMatchers("/actuator/**")
                        .denyAll() // métricas só pela porta de gestão
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/totp",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout", "/api/v1/auth/senha/esqueci",
                                "/api/v1/auth/senha/redefinir")
                        .permitAll()
                        // O gateway não tem usuário: o webhook se autentica pelo token do cabeçalho.
                        .requestMatchers(HttpMethod.POST, "/api/v1/webhooks/pagamentos")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .oauth2ResourceServer(o -> o.bearerTokenResolver(resolvedor)
                        .jwt(j -> j.jwtAuthenticationConverter(conversor))
                        .authenticationEntryPoint((req, res, e) -> escrever(res, json, HttpStatus.UNAUTHORIZED,
                                "nao-autenticado", "Faça login para continuar."))
                        .accessDeniedHandler((req, res, e) -> escrever(res, json, HttpStatus.FORBIDDEN,
                                "acesso-negado", "Seu perfil não tem permissão para esta ação.")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escrever(res, json, HttpStatus.UNAUTHORIZED,
                                "nao-autenticado", "Faça login para continuar.")))
                .addFilterAfter(limite,
                        org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class);
        return http.build();
    }

    private static void escrever(HttpServletResponse res, JsonMapper json, HttpStatus status, String codigo,
            String mensagem) throws IOException {
        ProblemDetail p = TratadorDeErros.problema(status, codigo, mensagem);
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(res.getOutputStream(), p);
    }
}
