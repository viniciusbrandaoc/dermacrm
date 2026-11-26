package br.com.dermacrm.compartilhado.seguranca;

/** Os cinco perfis da seção 6.1 do documento. */
public enum Perfil {
    ADMINISTRADOR(true), DERMATOLOGISTA(true), ENFERMAGEM(false), RECEPCAO(false), FINANCEIRO(false);

    private final boolean exigeTotp;

    Perfil(boolean exigeTotp) {
        this.exigeTotp = exigeTotp;
    }

    /** Médicos e administradores usam segundo fator (TOTP). */
    public boolean exigeTotp() {
        return exigeTotp;
    }
}
