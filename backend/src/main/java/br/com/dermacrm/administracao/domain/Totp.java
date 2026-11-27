package br.com.dermacrm.administracao.domain;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.OptionalLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * TOTP da RFC 6238 (HMAC-SHA1, 6 dígitos, passo de 30 s), compatível com Google Authenticator e
 * similares. Aceita um passo de tolerância para cada lado por causa de relógio.
 */
public final class Totp {

    public static final int PASSO_SEGUNDOS = 30;
    private static final int DIGITOS = 6;
    private static final int TOLERANCIA = 1;
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Totp() {
    }

    /** Segredo novo de 160 bits em Base32. */
    public static String novoSegredo() {
        byte[] bytes = new byte[20];
        ALEATORIO.nextBytes(bytes);
        return base32(bytes);
    }

    public static String uri(String emissor, String conta, String segredo) {
        String rotulo = enc(emissor) + ":" + enc(conta);
        return "otpauth://totp/" + rotulo + "?secret=" + segredo + "&issuer=" + enc(emissor)
                + "&algorithm=SHA1&digits=6&period=30";
    }

    /** Devolve o passo aceito (para impedir reuso) ou vazio se o código não confere. */
    public static OptionalLong verificar(String segredoBase32, String codigo, Instant agora) {
        if (codigo == null || !codigo.matches("^\\d{6}$")) {
            return OptionalLong.empty();
        }
        long passoAtual = agora.getEpochSecond() / PASSO_SEGUNDOS;
        byte[] chave = deBase32(segredoBase32);
        for (long p = passoAtual - TOLERANCIA; p <= passoAtual + TOLERANCIA; p++) {
            if (igualEmTempoConstante(gerar(chave, p), codigo)) {
                return OptionalLong.of(p);
            }
        }
        return OptionalLong.empty();
    }

    public static String gerar(byte[] chave, long passo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(chave, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(passo).array());
            int deslocamento = h[h.length - 1] & 0x0f;
            int binario = ((h[deslocamento] & 0x7f) << 24) | ((h[deslocamento + 1] & 0xff) << 16)
                    | ((h[deslocamento + 2] & 0xff) << 8) | (h[deslocamento + 3] & 0xff);
            return String.format("%0" + DIGITOS + "d", binario % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String gerarAgora(String segredoBase32, Instant agora) {
        return gerar(deBase32(segredoBase32), agora.getEpochSecond() / PASSO_SEGUNDOS);
    }

    static String base32(byte[] dados) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : dados) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                sb.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            sb.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return sb.toString();
    }

    static byte[] deBase32(String texto) {
        String limpo = texto.replace("=", "").replace(" ", "").toUpperCase();
        ByteBuffer saida = ByteBuffer.allocate(limpo.length() * 5 / 8);
        int buffer = 0;
        int bits = 0;
        for (char c : limpo.toCharArray()) {
            int v = BASE32.indexOf(c);
            if (v < 0) {
                throw new IllegalArgumentException("Base32 inválido");
            }
            buffer = (buffer << 5) | v;
            bits += 5;
            if (bits >= 8) {
                saida.put((byte) (buffer >> (bits - 8)));
                bits -= 8;
            }
        }
        return saida.array();
    }

    private static boolean igualEmTempoConstante(String a, String b) {
        return java.security.MessageDigest.isEqual(a.getBytes(), b.getBytes());
    }

    private static String enc(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }
}
