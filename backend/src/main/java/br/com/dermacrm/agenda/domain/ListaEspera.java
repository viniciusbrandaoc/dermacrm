package br.com.dermacrm.agenda.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.hibernate.envers.Audited;

/** Entrada da lista de espera: quem quer ser encaixado quando um horário vagar. */
@Entity
@Table(name = "lista_espera")
@Audited
public class ListaEspera extends EntidadeDaClinica {

    /** Hora local da clínica, usada para decidir manhã ou tarde e o dia do horário. */
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "profissional_id", updatable = false)
    private UUID profissionalId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PeriodoPreferido periodo;
    @Column(name = "a_partir_de", nullable = false)
    private LocalDate aPartirDe;
    private String observacao;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusListaEspera status = StatusListaEspera.ATIVA;

    protected ListaEspera() {
    }

    public ListaEspera(UUID pacienteId, UUID profissionalId, PeriodoPreferido periodo, LocalDate aPartirDe,
            String observacao) {
        this.pacienteId = pacienteId;
        this.profissionalId = profissionalId;
        this.periodo = periodo;
        this.aPartirDe = aPartirDe;
        this.observacao = observacao == null || observacao.isBlank() ? null : observacao.trim();
    }

    /** Serve para o horário: ativa, já na data, profissional igual (ou sem preferência) e período certo. */
    public boolean serveParaHorario(UUID profissional, Instant inicio) {
        var local = inicio.atZone(FUSO);
        return status == StatusListaEspera.ATIVA && !local.toLocalDate().isBefore(aPartirDe)
                && (profissionalId == null || profissionalId.equals(profissional)) && periodo.aceita(local
                        .toLocalTime());
    }

    public void remover() {
        if (status == StatusListaEspera.ATENDIDA) {
            throw new IllegalStateException("Entrada já atendida não pode ser removida");
        }
        status = StatusListaEspera.REMOVIDA;
    }

    public void atender() {
        if (status != StatusListaEspera.ATIVA) {
            throw new IllegalStateException("Só entrada ativa pode ser marcada como atendida");
        }
        status = StatusListaEspera.ATENDIDA;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getProfissionalId() {
        return profissionalId;
    }
    public PeriodoPreferido getPeriodo() {
        return periodo;
    }
    public LocalDate getAPartirDe() {
        return aPartirDe;
    }
    public String getObservacao() {
        return observacao;
    }
    public StatusListaEspera getStatus() {
        return status;
    }
}
