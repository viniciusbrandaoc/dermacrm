package br.com.dermacrm.prontuario.domain;

/** Uma linha da receita. Fica em JSONB dentro da receita, que é imutável depois de emitida. */
public record ItemDeReceita(String medicamento, String posologia, String quantidade, UsoDoMedicamento uso) {
}
