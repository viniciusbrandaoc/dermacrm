package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentoRealizado;
import br.com.dermacrm.relacionamento.RetornoDevido;
import br.com.dermacrm.relacionamento.domain.RegraDeRetorno;
import br.com.dermacrm.relacionamento.domain.RetornoProgramado;
import br.com.dermacrm.relacionamento.repository.RegraDeRetornoRepository;
import br.com.dermacrm.relacionamento.repository.RetornoProgramadoRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Ciclo do retorno: um procedimento realizado programa um contato por regra ativa (idempotente: o
 * mesmo evento entregue de novo não duplica) e, na data prevista, a tarefa diária publica
 * {@link RetornoDevido} e marca o retorno como enviado. Paciente inativo ou sem consentimento LGPD não recebe: o retorno é cancelado com motivo. Roda sem usuário, com o tenant da clínica.
 */
@Service
public class RetornosService {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final Logger log = LoggerFactory.getLogger(RetornosService.class);

    private final OperacaoDeSistema sistema;
    private final RegraDeRetornoRepository regras;
    private final RetornoProgramadoRepository retornos;
    private final AdministracaoApi administracao;
    private final ApplicationEventPublisher eventos;
    private final PacientesApi pacientes;

    RetornosService(OperacaoDeSistema sistema, RegraDeRetornoRepository regras, RetornoProgramadoRepository retornos,
            AdministracaoApi administracao, ApplicationEventPublisher eventos, PacientesApi pacientes) {
        this.sistema = sistema;
        this.regras = regras;
        this.retornos = retornos;
        this.administracao = administracao;
        this.eventos = eventos;
        this.pacientes = pacientes;
    }

    /** Programa um retorno por regra ativa do procedimento. Devolve quantos criou. */
    public int aoRealizarProcedimento(ProcedimentoRealizado e) {
        return sistema.comoClinica(e.clinicaId(), () -> {
            LocalDate dia = e.realizadoEm().atZone(FUSO).toLocalDate();
            int criados = 0;
            for (RegraDeRetorno regra : regras.ativasDoProcedimento(e.procedimentoId())) {
                if (retornos.existsByAgendamentoIdAndRegraId(e.agendamentoId(), regra.getId())) {
                    continue;
                }
                RetornoProgramado r = new RetornoProgramado(regra, e.pacienteId(), e.agendamentoId(), dia.plusMonths(
                        regra.getMesesDepois()));
                r.paraClinica(e.clinicaId());
                retornos.save(r);
                criados++;
            }
            return criados;
        });
    }

    /** Envia os retornos que venceram até hoje, clínica por clínica. Devolve quantos saíram. */
    public int emitirDevidos(Instant agora) {
        int total = 0;
        for (UUID clinicaId : sistema.comoSistema(administracao::clinicasAtivas)) {
            try {
                total += sistema.comoClinica(clinicaId, () -> emitirDaClinica(agora));
            } catch (RuntimeException ex) {
                // Uma clínica com problema não impede as outras; a próxima execução tenta de novo.
                log.error("Falha ao emitir retornos da clínica {}", clinicaId, ex);
            }
        }
        return total;
    }

    private int emitirDaClinica(Instant agora) {
        int emitidos = 0;
        for (RetornoProgramado r : retornos.devidos(agora.atZone(FUSO).toLocalDate())) {
            boolean regraVigente = regras.findById(r.getRegraId()).map(g -> g.isAtiva() && g.getExcluidaEm() == null)
                    .orElse(false);
            if (!regraVigente) {
                r.cancelar("Regra de retorno desativada ou excluída");
                continue;
            }
            if (!pacientes.aceitaContato(r.getPacienteId())) {
                r.cancelar("Paciente inativo ou sem consentimento de contato");
                continue;
            }
            eventos.publishEvent(new RetornoDevido(r.getId(), r.getClinicaId(), r.getPacienteId()));
            r.marcarEnviado(agora);
            emitidos++;
        }
        return emitidos;
    }
}
