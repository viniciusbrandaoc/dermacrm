package br.com.dermacrm.compartilhado.seguranca;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuração de segurança. Chaves e segredos vêm de variáveis de ambiente; em produção não há
 * padrão e a aplicação não sobe sem eles.
 *
 * @param jwtChavePrivada PEM PKCS#8 da chave RSA que assina o token de acesso
 * @param jwtChavePublica PEM X.509 da chave pública correspondente
 * @param gerarChavesSeAusentes só local, demo e teste: gera um par RSA na subida
 * @param chaveCifra Base64 de 32 bytes para AES-GCM (CPF, segredo de TOTP)
 * @param chaveHash Base64 de 32 bytes para HMAC de busca (hash do CPF)
 * @param cookieSeguro marca o cookie de refresh como Secure
 * @param totpObrigatorio exige o segundo fator de médicos e administradores; só o perfil demo põe false
 * @param urlFrontend base dos links enviados por email (recuperação de senha, convite)
 * @param corsOrigens origens do navegador autorizadas a chamar a API (vazio: só mesma origem); nunca {@code *}
 */
@ConfigurationProperties("dermacrm.seguranca")
public record PropriedadesDeSeguranca(String jwtChavePrivada, String jwtChavePublica, boolean gerarChavesSeAusentes,
        String chaveCifra, String chaveHash, boolean cookieSeguro, @DefaultValue("true") boolean totpObrigatorio,
        String urlFrontend, List<String> corsOrigens,
        Duration duracaoAcesso, Duration duracaoRefresh) {

    public static final String EMISSOR = "dermacrm";

    public PropriedadesDeSeguranca {
        duracaoAcesso = duracaoAcesso == null ? Duration.ofMinutes(15) : duracaoAcesso;
        duracaoRefresh = duracaoRefresh == null ? Duration.ofDays(7) : duracaoRefresh;
        urlFrontend = urlFrontend == null ? "http://localhost:5173" : urlFrontend;
        corsOrigens = corsOrigens == null ? List.of() : List.copyOf(corsOrigens);
        if (corsOrigens.stream().anyMatch(o -> o.contains("*"))) {
            throw new IllegalStateException("dermacrm.seguranca.cors-origens não aceita curinga; liste as origens");
        }
    }
}
