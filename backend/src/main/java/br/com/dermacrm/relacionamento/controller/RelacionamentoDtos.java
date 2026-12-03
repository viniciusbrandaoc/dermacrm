package br.com.dermacrm.relacionamento.controller;

import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.domain.OrigemLead;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.domain.StatusRetorno;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RelacionamentoDtos {

    private RelacionamentoDtos() {
    }

    public record LeadRequest(@NotBlank @Size(max = 160) String nome,
            @NotBlank @Pattern(regexp = "^[\\d()+\\-\\s]{10,20}$", message = "Telefone com DDD") String telefone,
            @Email @Size(max = 160) String email, @NotNull OrigemLead origem, @Size(max = 200) String interesse) {
    }

    public record MudarStatusLeadRequest(@NotNull StatusLead status, @Size(max = 300) String motivo) {
    }

    public record ConverterLeadRequest(@NotNull LocalDate dataNascimento, @NotNull PacientesApi.Sexo sexo) {
    }

    public record LeadDto(UUID id, String nome, String telefone, String email, OrigemLead origem, String interesse,
            StatusLead status, String motivoPerda, UUID pacienteId, Instant criadoEm) {
    }

    public record AniversarianteDto(UUID pacienteId, String nome, LocalDate dataNascimento, int dia, int idade) {
    }

    public record NpsRequest(@NotNull UUID pacienteId, @NotNull @Min(0) @Max(10) Integer nota,
            @Size(max = 500) String comentario) {
    }

    public record NpsRespostaDto(UUID id, UUID pacienteId, String pacienteNome, int nota, String comentario,
            Instant criadoEm) {
    }

    public record NpsResumoDto(double media, long total, List<NpsRespostaDto> recentes) {
    }

    public record RegraDeRetornoRequest(@NotNull UUID procedimentoId, @NotNull @Min(1) @Max(60) Integer mesesDepois,
            @NotBlank @Size(max = 300) String mensagem, Boolean ativa) {
    }

    public record RegraDeRetornoDto(UUID id, UUID procedimentoId, String procedimentoNome, int mesesDepois,
            String mensagem, boolean ativa) {
    }

    public record RetornoProgramadoDto(UUID id, UUID pacienteId, UUID procedimentoId, String procedimentoNome,
            LocalDate dataPrevista, String mensagem, StatusRetorno status, Instant enviadoEm) {
    }
}
