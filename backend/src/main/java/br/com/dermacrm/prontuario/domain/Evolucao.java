package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import org.hibernate.envers.Audited;

/**
 * Registro de um atendimento: queixa, exame físico, hipótese com CID 10, conduta e prescrição. Só o
 * autor edita, e só enquanto é rascunho. Assinada, fica imutável (o banco também garante); erro se
 * corrige invalidando com motivo e registrando outra.
 */
@Entity
@Table(name = "evolucao")
@Audited
public class Evolucao extends EntidadeDaClinica {

    private static final Pattern CID = Pattern.compile("^[A-Z][0-9]{2}(\\.[0-9])?$");

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "agendamento_id", updatable = false)
    private UUID agendamentoId;
    @Column(name = "profissional_id", nullable = false, updatable = false)
    private UUID profissionalId;
    private String queixa;
    @Column(name = "exame_fisico")
    private String exameFisico;
    @Column(name = "hipotese_cid")
    private String hipoteseCid;
    @Column(name = "hipotese_descricao")
    private String hipoteseDescricao;
    private String conduta;
    private String prescricao;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusEvolucao status = StatusEvolucao.RASCUNHO;
    @Column(name = "assinada_em")
    private Instant assinadaEm;
    @Column(name = "invalidada_em")
    private Instant invalidadaEm;
    @Column(name = "motivo_invalidacao")
    private String motivoInvalidacao;

    public record Conteudo(String queixa, String exameFisico, String hipoteseCid, String hipoteseDescricao,
            String conduta, String prescricao) {
    }

    protected Evolucao() {
    }

    public Evolucao(UUID pacienteId, UUID agendamentoId, UUID profissionalId, Conteudo conteudo) {
        this.pacienteId = pacienteId;
        this.agendamentoId = agendamentoId;
        this.profissionalId = profissionalId;
        preencher(conteudo);
    }

    public void alterar(UUID quem, Conteudo conteudo) {
        exigirAutor(quem);
        if (status != StatusEvolucao.RASCUNHO) {
            throw new IllegalStateException(
                    "Só o rascunho pode ser editado. Evolução assinada é invalidada com motivo.");
        }
        preencher(conteudo);
    }

    public void assinar(UUID quem) {
        exigirAutor(quem);
        if (status != StatusEvolucao.RASCUNHO) {
            throw new IllegalStateException("Esta evolução já foi assinada ou invalidada.");
        }
        if (vazio(queixa) && vazio(exameFisico) && vazio(conduta) && vazio(hipoteseCid)) {
            throw new IllegalStateException(
                    "Preencha ao menos a queixa, o exame, a hipótese ou a conduta antes de assinar.");
        }
        status = StatusEvolucao.ASSINADA;
        assinadaEm = Instant.now();
    }

    public void invalidar(UUID quem, String motivo) {
        exigirAutor(quem);
        if (status == StatusEvolucao.INVALIDADA) {
            throw new IllegalStateException("Esta evolução já foi invalidada.");
        }
        if (vazio(motivo)) {
            throw new IllegalArgumentException("Informe o motivo da invalidação.");
        }
        status = StatusEvolucao.INVALIDADA;
        invalidadaEm = Instant.now();
        motivoInvalidacao = motivo.strip();
    }

    private void exigirAutor(UUID quem) {
        if (!profissionalId.equals(quem)) {
            throw new IllegalStateException("Só quem registrou a evolução pode alterá-la, assiná-la ou invalidá-la.");
        }
    }

    private void preencher(Conteudo c) {
        String cid = vazio(c.hipoteseCid()) ? null : c.hipoteseCid().strip().toUpperCase();
        if (cid != null && !CID.matcher(cid).matches()) {
            throw new IllegalArgumentException("CID 10 inválido. Use o formato L70 ou L70.0.");
        }
        this.queixa = limpo(c.queixa());
        this.exameFisico = limpo(c.exameFisico());
        this.hipoteseCid = cid;
        this.hipoteseDescricao = limpo(c.hipoteseDescricao());
        this.conduta = limpo(c.conduta());
        this.prescricao = limpo(c.prescricao());
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }

    private static String limpo(String s) {
        return vazio(s) ? null : s.strip();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public UUID getAgendamentoId() {
        return agendamentoId;
    }

    public UUID getProfissionalId() {
        return profissionalId;
    }

    public String getQueixa() {
        return queixa;
    }

    public String getExameFisico() {
        return exameFisico;
    }

    public String getHipoteseCid() {
        return hipoteseCid;
    }

    public String getHipoteseDescricao() {
        return hipoteseDescricao;
    }

    public String getConduta() {
        return conduta;
    }

    public String getPrescricao() {
        return prescricao;
    }

    public StatusEvolucao getStatus() {
        return status;
    }

    public Instant getAssinadaEm() {
        return assinadaEm;
    }

    public Instant getInvalidadaEm() {
        return invalidadaEm;
    }

    public String getMotivoInvalidacao() {
        return motivoInvalidacao;
    }
}
