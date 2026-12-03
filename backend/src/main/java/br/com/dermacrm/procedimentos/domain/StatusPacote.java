package br.com.dermacrm.procedimentos.domain;

/** Situação do pacote. CANCELADO é gravado; ESGOTADO e VENCIDO são calculados do saldo e da validade. */
public enum StatusPacote {
    ATIVO, ESGOTADO, VENCIDO, CANCELADO
}
