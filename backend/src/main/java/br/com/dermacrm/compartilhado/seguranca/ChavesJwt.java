package br.com.dermacrm.compartilhado.seguranca;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Par RSA do JWT (RS256). Lido do ambiente; gerado na subida só quando permitido (local e teste). */
record ChavesJwt(RSAPublicKey publica, RSAPrivateKey privada) {

    private static final Logger log = LoggerFactory.getLogger(ChavesJwt.class);

    static ChavesJwt de(PropriedadesDeSeguranca props) {
        boolean temChaves = props.jwtChavePrivada() != null && !props.jwtChavePrivada().isBlank()
                && props.jwtChavePublica() != null && !props.jwtChavePublica().isBlank();
        if (temChaves) {
            return lerPem(props.jwtChavePublica(), props.jwtChavePrivada());
        }
        if (!props.gerarChavesSeAusentes()) {
            throw new IllegalStateException("Defina DERMACRM_SEGURANCA_JWT_CHAVE_PRIVADA e _PUBLICA. "
                    + "Geração automática só é permitida nos perfis local, demo e teste.");
        }
        log.warn("Gerando par RSA temporário para o JWT: tokens não sobrevivem a reinício");
        return gerar();
    }

    static ChavesJwt gerar() {
        try {
            KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
            gerador.initialize(2048);
            KeyPair par = gerador.generateKeyPair();
            return new ChavesJwt((RSAPublicKey) par.getPublic(), (RSAPrivateKey) par.getPrivate());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ChavesJwt lerPem(String publicaPem, String privadaPem) {
        try {
            KeyFactory fabrica = KeyFactory.getInstance("RSA");
            var publica = (RSAPublicKey) fabrica.generatePublic(new X509EncodedKeySpec(semCabecalho(publicaPem)));
            var privada = (RSAPrivateKey) fabrica.generatePrivate(new PKCS8EncodedKeySpec(semCabecalho(privadaPem)));
            return new ChavesJwt(publica, privada);
        } catch (Exception e) {
            throw new IllegalStateException("Chave JWT inválida", e);
        }
    }

    private static byte[] semCabecalho(String pem) {
        String base64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }
}
