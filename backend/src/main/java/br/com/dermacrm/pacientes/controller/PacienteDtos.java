package br.com.dermacrm.pacientes.controller;

import br.com.dermacrm.pacientes.domain.Fototipo;
import br.com.dermacrm.pacientes.domain.Sexo;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class PacienteDtos {

    private PacienteDtos() {
    }

    public record PacienteRequest(@NotBlank @Size(max = 160) String nome, @Size(max = 160) String nomeSocial,
            @NotNull @Past LocalDate dataNascimento, @NotNull Sexo sexo,
            @Pattern(regexp = "^(\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2})?$", message = "CPF com 11 dígitos") String cpf,
            @NotBlank @Pattern(regexp = "^[\\d()+\\-\\s]{10,20}$", message = "Telefone com DDD") String telefone,
            @Email @Size(max = 160) String email,
            @Pattern(regexp = "^(\\d{8})?$", message = "CEP com 8 dígitos") String cep,
            @Size(max = 160) String logradouro, @Size(max = 20) String numero, @Size(max = 80) String complemento,
            @Size(max = 80) String bairro, @Size(max = 80) String cidade,
            @Pattern(regexp = "^([A-Z]{2})?$", message = "UF com 2 letras") String uf, Fototipo fototipo,
            @Size(max = 1000) String alergias, @Size(max = 80) String convenio,
            @Size(max = 40) String numeroCarteirinha, @Size(max = 2000) String observacoes,
            Boolean consentimentoLgpd, Boolean consentimentoImagem, Boolean ativo) {
    }

    /** Linha da listagem: CPF sempre mascarado. */
    public record PacienteResumoDto(UUID id, String nome, String nomeSocial, LocalDate dataNascimento, int idade,
            String cpfMascarado, String telefone, String convenio, boolean ativo) {
    }

    public record PacienteDto(UUID id, String nome, String nomeSocial, LocalDate dataNascimento, int idade, Sexo sexo,
            String cpf, String telefone, String email, String cep, String logradouro, String numero,
            String complemento, String bairro, String cidade, String uf, Fototipo fototipo, String alergias,
            String convenio, String numeroCarteirinha, String observacoes, boolean consentimentoLgpd,
            Instant consentimentoLgpdEm, boolean consentimentoImagem, Instant consentimentoImagemEm, boolean ativo,
            Instant criadoEm, Instant atualizadoEm) {
    }

    public record EnderecoCepDto(String cep, String logradouro, String bairro, String cidade, String uf) {
    }
}
