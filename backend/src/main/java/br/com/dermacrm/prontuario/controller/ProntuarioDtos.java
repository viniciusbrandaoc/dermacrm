package br.com.dermacrm.prontuario.controller;

import br.com.dermacrm.prontuario.domain.SituacaoLesao;
import br.com.dermacrm.prontuario.domain.StatusEvolucao;
import br.com.dermacrm.prontuario.domain.TipoFoto;
import br.com.dermacrm.prontuario.domain.Vista;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ProntuarioDtos {

    private ProntuarioDtos() {
    }

    public record PacienteDoProntuarioDto(UUID id, String nome, LocalDate dataNascimento, Integer idade, String sexo,
            String fototipo, String alergias, String convenio, boolean ativo) {
    }

    public record AnamneseDto(@Size(max = 2000) String queixaPrincipal, @Size(max = 200) String exposicaoSolar,
            Boolean usaFotoprotetor, Boolean historicoFamiliarCancerPele, Boolean historicoPessoalCancerPele,
            @Size(max = 2000) String medicamentosEmUso, @Size(max = 2000) String comorbidades,
            @Size(max = 2000) String cirurgiasPrevias, @Size(max = 2000) String tratamentosAnteriores,
            @Size(max = 2000) String habitos, @Size(max = 4000) String observacoes) {
    }

    public record SalvarAnamneseRequest(Long versao, @NotNull @jakarta.validation.Valid AnamneseDto campos) {
    }

    public record AnamneseSalvaDto(AnamneseDto campos, Long versao) {
    }

    public record EvolucaoRequest(UUID agendamentoId, @Size(max = 4000) String queixa,
            @Size(max = 8000) String exameFisico, @Size(max = 8) String hipoteseCid,
            @Size(max = 200) String hipoteseDescricao, @Size(max = 8000) String conduta,
            @Size(max = 8000) String prescricao) {
    }

    public record AlterarEvolucaoRequest(@NotNull Long versao, @Size(max = 4000) String queixa,
            @Size(max = 8000) String exameFisico, @Size(max = 8) String hipoteseCid,
            @Size(max = 200) String hipoteseDescricao, @Size(max = 8000) String conduta,
            @Size(max = 8000) String prescricao) {
    }

    public record InvalidarEvolucaoRequest(@NotBlank @Size(max = 500) String motivo) {
    }

    public record EvolucaoDto(UUID id, UUID agendamentoId, UUID profissionalId, String profissionalNome,
            String queixa, String exameFisico, String hipoteseCid, String hipoteseDescricao, String conduta,
            String prescricao, StatusEvolucao status, Instant criadoEm, Instant assinadaEm, Instant invalidadaEm,
            String motivoInvalidacao, boolean minha, Long versao) {
    }

    /** Só o que a linha do tempo mostra de uma evolução assinada: nada do texto livre. */
    public record EvolucaoResumoDto(UUID id, Instant assinadaEm, String profissionalNome, String hipoteseCid,
            String hipoteseDescricao) {
    }

    public record NovaLesaoRequest(@NotNull Vista vista,
            @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal x,
            @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal y, @NotBlank @Size(max = 80) String regiao,
            @Size(max = 1000) String descricao) {
    }

    public record AlterarLesaoRequest(@NotNull Long versao, @NotBlank @Size(max = 80) String regiao,
            @Size(max = 1000) String descricao, @NotNull SituacaoLesao situacao) {
    }

    public record LesaoDto(UUID id, Vista vista, BigDecimal x, BigDecimal y, String regiao, String descricao,
            SituacaoLesao situacao, long quantidadeDeFotos, LocalDate ultimaFoto, Instant criadoEm, Long versao) {
    }

    public record FotoDto(UUID id, UUID lesaoId, TipoFoto tipo, LocalDate tiradaEm, String observacao, int largura,
            int altura, String url, String urlMiniatura, Instant enviadaEm) {
    }

    public record ProntuarioDto(PacienteDoProntuarioDto paciente, boolean limitado, AnamneseDto anamnese,
            Long versaoAnamnese, List<EvolucaoDto> evolucoes, List<LesaoDto> lesoes) {
    }
}
