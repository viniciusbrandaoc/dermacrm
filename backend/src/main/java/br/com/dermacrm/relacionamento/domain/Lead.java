package br.com.dermacrm.relacionamento.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Contato comercial que ainda não é paciente. Não carrega dado clínico. */
@Entity
@Table(name = "lead")
public class Lead extends EntidadeDaClinica {

    @Column(nullable = false)
    private String nome;
    @Column(nullable = false)
    private String telefone;
    private String email;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigemLead origem;
    private String interesse;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusLead status = StatusLead.NOVO;
    @Column(name = "motivo_perda")
    private String motivoPerda;
    @Column(name = "paciente_id")
    private UUID pacienteId;
    @Column(name = "anonimizado_em")
    private Instant anonimizadoEm;

    protected Lead() {
    }

    public Lead(String nome, String telefone, String email, OrigemLead origem, String interesse) {
        editar(nome, telefone, email, origem, interesse);
    }

    public void editar(String nome, String telefone, String email, OrigemLead origem, String interesse) {
        this.nome = nome.trim();
        this.telefone = telefone.trim();
        this.email = vazioParaNulo(email);
        this.origem = origem;
        this.interesse = vazioParaNulo(interesse);
    }

    /** Move no funil. Convertido é final; perdido pede motivo e só volta para NOVO. */
    public void mudarStatus(StatusLead novo, String motivo) {
        if (novo == StatusLead.CONVERTIDO) {
            throw new IllegalStateException("Para converter, use a conversão em paciente");
        }
        if (status == StatusLead.CONVERTIDO) {
            throw new IllegalStateException("Lead já convertido não muda de etapa");
        }
        if (status == StatusLead.PERDIDO && novo != StatusLead.NOVO) {
            throw new IllegalStateException("Lead perdido só pode ser reaberto como novo");
        }
        if (novo == StatusLead.PERDIDO) {
            if (motivo == null || motivo.isBlank()) {
                throw new IllegalArgumentException("Informe o motivo da perda");
            }
            motivoPerda = motivo.trim();
        } else {
            motivoPerda = null;
        }
        status = novo;
    }

    public void converter(UUID pacienteId) {
        if (status == StatusLead.CONVERTIDO) {
            throw new IllegalStateException("Lead já foi convertido");
        }
        if (status == StatusLead.PERDIDO) {
            throw new IllegalStateException("Lead perdido: reabra antes de converter");
        }
        this.pacienteId = pacienteId;
        this.status = StatusLead.CONVERTIDO;
        this.motivoPerda = null;
    }

    /** LGPD: troca os dados pessoais por valores anônimos. Mantém origem e status para o funil histórico. */
    public void anonimizar(Instant quando) {
        this.nome = "Lead anonimizado";
        this.telefone = "anonimizado";
        this.email = null;
        this.interesse = null;
        // O check ck_lead_perdido_com_motivo exige motivo em lead PERDIDO; o texto livre original é
        // descartado.
        this.motivoPerda = status == StatusLead.PERDIDO ? "anonimizado" : null;
        this.anonimizadoEm = quando;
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
    public String getTelefone() {
        return telefone;
    }
    public String getEmail() {
        return email;
    }
    public OrigemLead getOrigem() {
        return origem;
    }
    public String getInteresse() {
        return interesse;
    }
    public StatusLead getStatus() {
        return status;
    }
    public String getMotivoPerda() {
        return motivoPerda;
    }
    public Instant getAnonimizadoEm() {
        return anonimizadoEm;
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
}
