package br.com.dermacrm.administracao.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Segredos aleatórios de 256 bits (refresh, desafio, links) e o hash que vai para o banco. */
final class Segredos {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Segredos() {
    }

    static String novo() {
        byte[] b = new byte[32];
        ALEATORIO.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String hash(String bruto) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bruto.getBytes(
                    StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
