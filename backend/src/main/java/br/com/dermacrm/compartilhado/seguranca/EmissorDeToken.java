package br.com.dermacrm.compartilhado.seguranca;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Emite o token de acesso JWT RS256 de 15 minutos. */
@Component
public class EmissorDeToken {

    private final JwtEncoder encoder;
    private final PropriedadesDeSeguranca props;

    EmissorDeToken(JwtEncoder encoder, PropriedadesDeSeguranca props) {
        this.encoder = encoder;
        this.props = props;
    }

    public record TokenEmitido(String valor, Instant expiraEm) {
    }

    public TokenEmitido emitir(UUID usuarioId, UUID clinicaId, String email, Collection<Perfil> perfis) {
        Instant agora = Instant.now();
        Instant expira = agora.plus(props.duracaoAcesso());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(PropriedadesDeSeguranca.EMISSOR)
                .subject(usuarioId.toString())
                .id(UUID.randomUUID().toString())
                .issuedAt(agora)
                .expiresAt(expira)
                .claim(UsuarioAtual.CLAIM_CLINICA, clinicaId.toString())
                .claim(UsuarioAtual.CLAIM_EMAIL, email)
                .claim(UsuarioAtual.CLAIM_PERFIS, perfis.stream().map(Enum::name).sorted().toList())
                .build();
        JwsHeader cabecalho = JwsHeader.with(SignatureAlgorithm.RS256).build();
        String valor = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenEmitido(valor, expira);
    }
}
