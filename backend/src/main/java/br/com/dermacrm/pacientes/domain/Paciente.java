package br.com.dermacrm.pacientes.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Cadastro do paciente. O CPF nunca fica em claro no banco: vai cifrado e com um hash separado para
 * busca (seção 4.3). Paciente não é apagado; é desativado.
 */
@Entity
@Table(name = "paciente")
public class Paciente extends EntidadeDaClinica {

    @Column(nullable = false)
    private String nome;
    @Column(name = "nome_social")
    private String nomeSocial;
    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sexo sexo;
    @Column(name = "cpf_cifrado")
    private String cpfCifrado;
    @Column(name = "cpf_hash")
    private String cpfHash;
    @Column(nullable = false)
    private String telefone;
    @Column(name = "telefone_digitos", nullable = false)
    private String telefoneDigitos;
    private String email;
    private String cep;
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
    @Enumerated(EnumType.STRING)
    private Fototipo fototipo;
    private String alergias;
    private String convenio;
    @Column(name = "numero_carteirinha")
    private String numeroCarteirinha;
    private String observacoes;
    @Column(name = "consentimento_lgpd", nullable = false)
    private boolean consentimentoLgpd;
    @Column(name = "consentimento_lgpd_em")
    private Instant consentimentoLgpdEm;
    @Column(name = "consentimento_imagem", nullable = false)
    private boolean consentimentoImagem;
    @Column(name = "consentimento_imagem_em")
    private Instant consentimentoImagemEm;
    @Column(nullable = false)
    private boolean ativo = true;

    protected Paciente() {
    }

    /** Dados editáveis do cadastro (o CPF entra já cifrado e com o hash). */
    public record Dados(String nome, String nomeSocial, LocalDate dataNascimento, Sexo sexo, String telefone,
            String email, String cep, String logradouro, String numero, String complemento, String bairro,
            String cidade, String uf, Fototipo fototipo, String alergias, String convenio, String numeroCarteirinha,
            String observacoes, boolean consentimentoLgpd, boolean consentimentoImagem, boolean ativo) {
    }

    public Paciente(Dados dados, String cpfCifrado, String cpfHash, Instant agora) {
        aplicar(dados, cpfCifrado, cpfHash, agora);
    }

    public void aplicar(Dados d, String cpfCifrado, String cpfHash, Instant agora) {
        if (d.dataNascimento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data de nascimento no futuro");
        }
        this.nome = d.nome().trim();
        this.nomeSocial = vazioParaNulo(d.nomeSocial());
        this.dataNascimento = d.dataNascimento();
        this.sexo = d.sexo();
        this.cpfCifrado = cpfCifrado;
        this.cpfHash = cpfHash;
        this.telefone = d.telefone().trim();
        this.telefoneDigitos = d.telefone().replaceAll("\\D", "");
        this.email = vazioParaNulo(d.email());
        this.cep = vazioParaNulo(d.cep());
        this.logradouro = vazioParaNulo(d.logradouro());
        this.numero = vazioParaNulo(d.numero());
        this.complemento = vazioParaNulo(d.complemento());
        this.bairro = vazioParaNulo(d.bairro());
        this.cidade = vazioParaNulo(d.cidade());
        this.uf = vazioParaNulo(d.uf());
        this.fototipo = d.fototipo();
        this.alergias = vazioParaNulo(d.alergias());
        this.convenio = vazioParaNulo(d.convenio());
        this.numeroCarteirinha = vazioParaNulo(d.numeroCarteirinha());
        this.observacoes = vazioParaNulo(d.observacoes());
        // A data do consentimento é a do momento em que ele foi dado (seção 6.2).
        if (d.consentimentoLgpd() && !consentimentoLgpd) {
            consentimentoLgpdEm = agora;
        }
        if (!d.consentimentoLgpd()) {
            consentimentoLgpdEm = null;
        }
        if (d.consentimentoImagem() && !consentimentoImagem) {
            consentimentoImagemEm = agora;
        }
        if (!d.consentimentoImagem()) {
            consentimentoImagemEm = null;
        }
        this.consentimentoLgpd = d.consentimentoLgpd();
        this.consentimentoImagem = d.consentimentoImagem();
        this.ativo = d.ativo();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    private static String vazioParaNulo(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    public String getNome() {
        return nome;
    }
    public String getNomeSocial() {
        return nomeSocial;
    }
    public LocalDate getDataNascimento() {
        return dataNascimento;
    }
    public Sexo getSexo() {
        return sexo;
    }
    public String getCpfCifrado() {
        return cpfCifrado;
    }
    public String getCpfHash() {
        return cpfHash;
    }
    public String getTelefone() {
        return telefone;
    }
    public String getEmail() {
        return email;
    }
    public String getCep() {
        return cep;
    }
    public String getLogradouro() {
        return logradouro;
    }
    public String getNumero() {
        return numero;
    }
    public String getComplemento() {
        return complemento;
    }
    public String getBairro() {
        return bairro;
    }
    public String getCidade() {
        return cidade;
    }
    public String getUf() {
        return uf;
    }
    public Fototipo getFototipo() {
        return fototipo;
    }
    public String getAlergias() {
        return alergias;
    }
    public String getConvenio() {
        return convenio;
    }
    public String getNumeroCarteirinha() {
        return numeroCarteirinha;
    }
    public String getObservacoes() {
        return observacoes;
    }
    public boolean isConsentimentoLgpd() {
        return consentimentoLgpd;
    }
    public Instant getConsentimentoLgpdEm() {
        return consentimentoLgpdEm;
    }
    public boolean isConsentimentoImagem() {
        return consentimentoImagem;
    }
    public Instant getConsentimentoImagemEm() {
        return consentimentoImagemEm;
    }
    public boolean isAtivo() {
        return ativo;
    }
}
