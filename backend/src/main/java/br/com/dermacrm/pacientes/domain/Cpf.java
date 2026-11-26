package br.com.dermacrm.pacientes.domain;

/** CPF validado pelos dígitos verificadores. Guarda só os 11 dígitos. */
public record Cpf(String digitos) {

    public Cpf {
        if (!valido(digitos)) {
            throw new IllegalArgumentException("CPF inválido");
        }
    }

    public static Cpf de(String texto) {
        return new Cpf(texto == null ? null : texto.replaceAll("\\D", ""));
    }

    public static boolean valido(String texto) {
        if (texto == null) {
            return false;
        }
        String d = texto.replaceAll("\\D", "");
        if (d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        return digito(d, 9) == d.charAt(9) - '0' && digito(d, 10) == d.charAt(10) - '0';
    }

    private static int digito(String d, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (d.charAt(i) - '0') * (tamanho + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    public String formatado() {
        return digitos.substring(0, 3) + "." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-"
                + digitos.substring(9);
    }
}
