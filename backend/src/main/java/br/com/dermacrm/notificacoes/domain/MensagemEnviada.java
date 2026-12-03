package br.com.dermacrm.notificacoes.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Registro de uma mensagem preparada para o paciente ou de um aviso à recepção. O destino fica
 * mascarado: o telefone ou email completo nunca é copiado para cá.
 */
@Entity
@Table(name = "mensagem_enviada")
public class MensagemEnviada extends EntidadeDaClinica {

    public enum Canal {
        WHATSAPP, EMAIL, SISTEMA
    }

    public enum Tipo {
        CONFIRMACAO, LEMBRETE, CANCELAMENTO, AVISO_LEAD, RETORNO
    }

    public enum Status {
        ENVIADA, FALHA
    }

    /** O que o paciente respondeu à mensagem (simulado na demonstração). */
    public enum Resposta {
        CONFIRMOU, CANCELOU
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private Canal canal;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private Tipo tipo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;
    @Column(nullable = false, updatable = false)
    private String destino;
    @Column(nullable = false, updatable = false)
    private String conteudo;
    @Column(name = "paciente_id", updatable = false)
    private UUID pacienteId;
    @Column(name = "agendamento_id", updatable = false)
    private UUID agendamentoId;
    @Column(nullable = false)
    private int tentativas;
    private String erro;
    @Enumerated(EnumType.STRING)
    private Resposta resposta;

    protected MensagemEnviada() {
    }

    public MensagemEnviada(Canal canal, Tipo tipo, String destino, String conteudo, UUID pacienteId,
            UUID agendamentoId, int tentativas, String erro) {
        this.canal = canal;
        this.tipo = tipo;
        this.destino = destino;
        this.conteudo = conteudo;
        this.pacienteId = pacienteId;
        this.agendamentoId = agendamentoId;
        this.tentativas = tentativas;
        this.erro = erro;
        this.status = erro == null ? Status.ENVIADA : Status.FALHA;
    }

    /** A resposta só vale para confirmação ou lembrete de WhatsApp entregue e ainda sem resposta. */
    public boolean aceitaResposta() {
        return canal == Canal.WHATSAPP && (tipo == Tipo.CONFIRMACAO || tipo == Tipo.LEMBRETE)
                && status == Status.ENVIADA && resposta == null && agendamentoId != null;
    }

    public void registrarResposta(Resposta resposta) {
        if (!aceitaResposta()) {
            throw new IllegalStateException("Esta mensagem não aceita resposta");
        }
        this.resposta = resposta;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public Canal getCanal() {
        return canal;
    }
    public Tipo getTipo() {
        return tipo;
    }
    public Status getStatus() {
        return status;
    }
    public String getDestino() {
        return destino;
    }
    public String getConteudo() {
        return conteudo;
    }
    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getAgendamentoId() {
        return agendamentoId;
    }
    public int getTentativas() {
        return tentativas;
    }
    public String getErro() {
        return erro;
    }
    public Resposta getResposta() {
        return resposta;
    }
}
