package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

/** Quem usa o sistema. Regras de bloqueio e segundo fator ficam aqui, testáveis sem Spring. */
@Entity
@Table(name = "usuario")
@Audited
public class Usuario extends EntidadeDaClinica {

    public static final int MAXIMO_FALHAS = 5;
    public static final Duration TEMPO_BLOQUEIO = Duration.ofMinutes(15);

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String email;

    @NotAudited
    @Column(name = "senha_hash")
    private String senhaHash;

    @Column(nullable = false)
    private boolean ativo = true;

    @NotAudited
    @Column(name = "falhas_login", nullable = false)
    private int falhasLogin;

    @NotAudited
    @Column(name = "bloqueado_ate")
    private Instant bloqueadoAte;

    @NotAudited
    @Column(name = "totp_segredo")
    private String totpSegredoCifrado;

    @NotAudited
    @Column(name = "totp_ativo", nullable = false)
    private boolean totpAtivo;

    @NotAudited
    @Column(name = "totp_ultimo_passo")
    private Long totpUltimoPasso;

    @Embedded
    private DadosProfissionais profissional;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_perfil", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "perfil", nullable = false)
    @Enumerated(EnumType.STRING)
    private Set<Perfil> perfis = EnumSet.noneOf(Perfil.class);

    protected Usuario() {
    }

    public Usuario(String nome, String email, Set<Perfil> perfis, DadosProfissionais profissional) {
        atualizar(nome, email, perfis, profissional, true);
    }

    public void atualizar(String nome, String email, Set<Perfil> perfis, DadosProfissionais profissional,
            boolean ativo) {
        if (perfis == null || perfis.isEmpty()) {
            throw new IllegalArgumentException("Usuário precisa de pelo menos um perfil");
        }
        this.nome = nome;
        this.email = email.trim().toLowerCase();
        this.perfis.clear();
        this.perfis.addAll(perfis);
        this.profissional = profissional;
        this.ativo = ativo;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public boolean bloqueado(Instant agora) {
        return bloqueadoAte != null && agora.isBefore(bloqueadoAte);
    }

    /** Conta uma falha (senha ou código errado). Na quinta, bloqueia por 15 minutos e devolve true. */
    public boolean registrarFalha(Instant agora) {
        falhasLogin++;
        if (falhasLogin >= MAXIMO_FALHAS) {
            bloqueadoAte = agora.plus(TEMPO_BLOQUEIO);
            falhasLogin = 0;
            return true;
        }
        return false;
    }

    public void registrarSucesso() {
        falhasLogin = 0;
        bloqueadoAte = null;
    }

    /** Médico e administrador sempre; e quem já ativou o TOTP continua usando, mesmo mudando de perfil. */
    public boolean exigeTotp() {
        return totpAtivo || perfis.stream().anyMatch(Perfil::exigeTotp);
    }

    public void definirSenha(String hash) {
        this.senhaHash = hash;
        registrarSucesso();
    }

    public void prepararTotp(String segredoCifrado) {
        this.totpSegredoCifrado = segredoCifrado;
        this.totpAtivo = false;
        this.totpUltimoPasso = null;
    }

    public void ativarTotp() {
        this.totpAtivo = true;
    }

    public void redefinirTotp() {
        prepararTotp(null);
    }

    /** Aceita cada passo de 30 s uma vez só: impede reaproveitar um código já usado. */
    public boolean aceitarPassoTotp(long passo) {
        if (totpUltimoPasso != null && passo <= totpUltimoPasso) {
            return false;
        }
        totpUltimoPasso = passo;
        return true;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public int getFalhasLogin() {
        return falhasLogin;
    }

    public Instant getBloqueadoAte() {
        return bloqueadoAte;
    }

    public String getTotpSegredoCifrado() {
        return totpSegredoCifrado;
    }

    public boolean isTotpAtivo() {
        return totpAtivo;
    }

    public DadosProfissionais getProfissional() {
        return profissional;
    }

    public Set<Perfil> getPerfis() {
        return Set.copyOf(perfis);
    }
}
