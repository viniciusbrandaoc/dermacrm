package br.com.dermacrm.compartilhado.log;

/**
 * Máscaras para qualquer dado pessoal que precise aparecer em log. Regra: log nunca tem dado
 * clínico, e CPF, telefone e email só aparecem mascarados.
 */
public final class Mascara {

    private Mascara() {
    }

    /** 123.456.789-09 vira ***.***.789-** (mostra só 3 dígitos do meio). */
    public static String cpf(String cpf) {
        if (cpf == null) {
            return null;
        }
        String d = cpf.replaceAll("\\D", "");
        if (d.length() != 11) {
            return "***";
        }
        return "***.***." + d.substring(6, 9) + "-**";
    }

    /** (61) 99999-1234 vira (**) *****-1234. */
    public static String telefone(String telefone) {
        if (telefone == null) {
            return null;
        }
        String d = telefone.replaceAll("\\D", "");
        if (d.length() < 4) {
            return "***";
        }
        return "(**) *****-" + d.substring(d.length() - 4);
    }

    /** maria.silva@exemplo.com vira m***@exemplo.com. */
    public static String email(String email) {
        if (email == null) {
            return null;
        }
        int arroba = email.indexOf('@');
        if (arroba <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(arroba);
    }
}
