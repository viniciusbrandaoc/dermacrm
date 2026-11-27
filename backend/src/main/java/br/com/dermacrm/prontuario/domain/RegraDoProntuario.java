package br.com.dermacrm.prontuario.domain;

/** Regra do prontuário violada. Só a mensagem desta exceção chega ao usuário (422). */
public class RegraDoProntuario extends RuntimeException {

    public RegraDoProntuario(String mensagem) {
        super(mensagem);
    }
}
