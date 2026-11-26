package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.domain.TipoEquipamento;
import br.com.dermacrm.administracao.domain.TipoSala;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Contratos de entrada e saída do módulo de administração. Nunca exponha entidade. */
public final class Dtos {

    private Dtos() {
    }

    /** Senha: 10 a 72 caracteres (limite do BCrypt), com letra e número. */
    static final String SENHA_FORTE = "^(?=.*[A-Za-z])(?=.*\\d).{10,72}$";

    // Autenticação
    public record LoginRequest(@NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 72) String senha) {
    }

    public record TotpRequest(@NotBlank @Size(max = 64) String desafio,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Informe os 6 dígitos") String codigo) {
    }

    public record EsqueciSenhaRequest(@NotBlank @Email @Size(max = 160) String email) {
    }

    public record RedefinirSenhaRequest(@NotBlank @Size(max = 64) String token,
            @NotBlank @Pattern(regexp = SENHA_FORTE, message = "Use de 10 a 72 caracteres, com letras e números") String novaSenha) {
    }

    public record UsuarioLogadoDto(UUID id, String nome, String email, UUID clinicaId, String clinicaNome,
            Set<Perfil> perfis, Set<Permissao> permissoes) {
    }

    /** Resposta de cada etapa do login. O refresh vai só no cookie HttpOnly. */
    public record LoginResponse(String etapa, String desafio, String otpauthUri, String segredoTotp, String tokenAcesso,
            Instant expiraEm, UsuarioLogadoDto usuario) {
    }

    // Clínica
    public record ClinicaDto(UUID id, String nome, String cnpj, String telefone, String email, String dpoNome,
            String dpoEmail) {
    }

    public record ClinicaRequest(@NotBlank @Size(max = 160) String nome,
            @Pattern(regexp = "^\\d{14}$", message = "CNPJ com 14 dígitos") String cnpj,
            @Size(max = 20) String telefone, @Email @Size(max = 160) String email, @Size(max = 160) String dpoNome,
            @Email @Size(max = 160) String dpoEmail) {
    }

    // Estrutura
    public record EnderecoDto(@Pattern(regexp = "^\\d{8}$", message = "CEP com 8 dígitos") String cep,
            @Size(max = 160) String logradouro, @Size(max = 20) String numero, @Size(max = 80) String complemento,
            @Size(max = 80) String bairro, @Size(max = 80) String cidade,
            @Pattern(regexp = "^[A-Z]{2}$", message = "UF com 2 letras") String uf) {
    }

    public record UnidadeDto(UUID id, String nome, String telefone, EnderecoDto endereco, boolean ativa) {
    }

    public record UnidadeRequest(@NotBlank @Size(max = 120) String nome, @Size(max = 20) String telefone,
            @Valid EnderecoDto endereco, Boolean ativa) {
    }

    public record SalaDto(UUID id, UUID unidadeId, String nome, TipoSala tipo, boolean ativa) {
    }

    public record SalaRequest(@NotNull UUID unidadeId, @NotBlank @Size(max = 80) String nome, @NotNull TipoSala tipo,
            Boolean ativa) {
    }

    public record EquipamentoDto(UUID id, UUID unidadeId, String nome, TipoEquipamento tipo, String numeroSerie,
            boolean ativo) {
    }

    public record EquipamentoRequest(@NotNull UUID unidadeId, @NotBlank @Size(max = 80) String nome,
            @NotNull TipoEquipamento tipo, @Size(max = 60) String numeroSerie, Boolean ativo) {
    }

    // Usuários
    public record DadosProfissionaisDto(@Size(max = 20) String crm,
            @Pattern(regexp = "^[A-Z]{2}$", message = "UF com 2 letras") String crmUf, @Size(max = 20) String rqe,
            @Size(max = 80) String especialidade) {
    }

    public record UsuarioDto(UUID id, String nome, String email, Set<Perfil> perfis, DadosProfissionaisDto profissional,
            boolean ativo, boolean totpAtivo, boolean senhaDefinida) {
    }

    public record UsuarioRequest(@NotBlank @Size(max = 160) String nome, @NotBlank @Email @Size(max = 160) String email,
            @NotEmpty Set<Perfil> perfis, @Valid DadosProfissionaisDto profissional, Boolean ativo) {
    }

    public record PerfilDto(Perfil perfil, boolean exigeTotp, Set<Permissao> permissoes) {
    }

    // Parâmetros
    public record ParametroDto(String chave, String valor, String padrao, String descricao) {
    }

    public record ParametroRequest(@NotBlank @Size(max = 500) String valor) {
    }
}
