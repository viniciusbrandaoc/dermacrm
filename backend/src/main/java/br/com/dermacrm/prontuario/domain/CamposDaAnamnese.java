package br.com.dermacrm.prontuario.domain;

/**
 * Campos da anamnese dermatológica gravados em JSONB. Fototipo e alergias não entram aqui: a fonte é
 * o cadastro do paciente, para não haver duas versões do mesmo dado.
 */
public record CamposDaAnamnese(String queixaPrincipal, String exposicaoSolar, Boolean usaFotoprotetor,
        Boolean historicoFamiliarCancerPele, Boolean historicoPessoalCancerPele, String medicamentosEmUso,
        String comorbidades, String cirurgiasPrevias, String tratamentosAnteriores, String habitos,
        String observacoes) {

    public static CamposDaAnamnese vazia() {
        return new CamposDaAnamnese(null, null, null, null, null, null, null, null, null, null, null);
    }
}
