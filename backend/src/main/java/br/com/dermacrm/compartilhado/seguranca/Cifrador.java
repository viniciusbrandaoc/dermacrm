package br.com.dermacrm.compartilhado.seguranca;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Cifra na aplicação (seção 6.2): AES-256-GCM para guardar dado sensível (CPF, segredo de TOTP) e
 * HMAC-SHA256 para gerar o hash de busca. As chaves vêm do ambiente.
 */
@Component
public class Cifrador {

    private static final int TAMANHO_IV = 12;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final SecretKeySpec chaveCifra;
    private final SecretKeySpec chaveHash;

    Cifrador(PropriedadesDeSeguranca props) {
        this.chaveCifra = new SecretKeySpec(chave(props.chaveCifra(), "chave-cifra"), "AES");
        this.chaveHash = new SecretKeySpec(chave(props.chaveHash(), "chave-hash"), "HmacSHA256");
    }

    public String cifrar(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            byte[] iv = new byte[TAMANHO_IV];
            ALEATORIO.nextBytes(iv);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.ENCRYPT_MODE, chaveCifra, new GCMParameterSpec(128, iv));
            byte[] cifrado = cifra.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length).put(iv)
                    .put(cifrado).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar", e);
        }
    }

    public String decifrar(String base64) {
        if (base64 == null) {
            return null;
        }
        try {
            byte[] tudo = Base64.getDecoder().decode(base64);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.DECRYPT_MODE, chaveCifra, new GCMParameterSpec(128, tudo, 0, TAMANHO_IV));
            return new String(cifra.doFinal(tudo, TAMANHO_IV, tudo.length - TAMANHO_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao decifrar", e);
        }
    }

    /** Hash determinístico para buscar por igualdade sem guardar o valor em claro. */
    public String hashDeBusca(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chaveHash);
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao gerar hash", e);
        }
    }

    private static byte[] chave(String base64, String nome) {
        if (base64 == null || base64.isBlank()) {
            throw new IllegalStateException("Defina dermacrm.seguranca." + nome + " (Base64 de 32 bytes)");
        }
        byte[] bytes = Base64.getDecoder().decode(base64);
        if (bytes.length != 32) {
            throw new IllegalStateException("dermacrm.seguranca." + nome + " precisa ter 32 bytes");
        }
        return bytes;
    }
}
