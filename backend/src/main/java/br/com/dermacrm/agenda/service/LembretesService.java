package br.com.dermacrm.agenda.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.LembreteDevido;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Lembretes de atendimento. Para cada antecedência da clínica (24 h e 2 h por padrão), um agendamento
 * agendado ou confirmado recebe um único {@link LembreteDevido}: quem registra a linha em
 * {@code lembrete_emitido} (única por agendamento, antecedência e horário) é quem publica, então
 * reexecução e segunda instância não repetem. Remarcar muda o horário alvo e libera um lembrete novo.
 *
 * <p>A antecedência vale para início dentro da sua faixa: depois da próxima menor (ou de agora) até
 * ela mesma. Quem é agendado a menos de 2 h do início só recebe o de 2 h, nunca o de 24 h atrasado.
 */
@Service
public class LembretesService {

    private static final Logger log = LoggerFactory.getLogger(LembretesService.class);
    private static final EnumSet<StatusAgendamento> COM_LEMBRETE = EnumSet.of(StatusAgendamento.AGENDADO,
            StatusAgendamento.CONFIRMADO);

    private final OperacaoDeSistema sistema;
    private final AgendamentoRepository agendamentos;
    private final AdministracaoApi administracao;
    private final ApplicationEventPublisher eventos;

    LembretesService(OperacaoDeSistema sistema, AgendamentoRepository agendamentos, AdministracaoApi administracao,
            ApplicationEventPublisher eventos) {
        this.sistema = sistema;
        this.agendamentos = agendamentos;
        this.administracao = administracao;
        this.eventos = eventos;
    }

    /** Roda sem usuário: uma transação por clínica, com o tenant da própria clínica. Devolve quantos emitiu. */
    public int emitirDevidos(Instant agora) {
        int total = 0;
        for (UUID clinicaId : sistema.comoSistema(administracao::clinicasAtivas)) {
            try {
                total += sistema.comoClinica(clinicaId, () -> emitirDaClinica(agora));
            } catch (RuntimeException e) {
                // Uma clínica com problema não impede as outras; a próxima execução tenta de novo.
                log.error("Falha ao emitir lembretes da clínica {}", clinicaId, e);
            }
        }
        return total;
    }

    private int emitirDaClinica(Instant agora) {
        List<Integer> horas = administracao.lembretesHoras();
        if (horas.isEmpty()) {
            return 0;
        }
        int emitidos = 0;
        for (Agendamento a : agendamentos.comInicioEntre(COM_LEMBRETE, agora, agora.plus(Duration.ofHours(horas
                .getFirst())))) {
            for (int i = 0; i < horas.size(); i++) {
                int menorSeguinte = i + 1 < horas.size() ? horas.get(i + 1) : 0;
                boolean naFaixa = a.getInicio().isAfter(agora.plus(Duration.ofHours(menorSeguinte))) && !a.getInicio()
                        .isAfter(agora.plus(Duration.ofHours(horas.get(i))));
                if (naFaixa && agendamentos.registrarLembrete(UUID.randomUUID(), a.getClinicaId(), a.getId(), horas.get(
                        i), a.getInicio(), agora) == 1) {
                    eventos.publishEvent(new LembreteDevido(a.getId(), a.getClinicaId(), a.getPacienteId(), a
                            .getProfissionalId(), a.getInicio(), horas.get(i)));
                    emitidos++;
                }
            }
        }
        return emitidos;
    }
}
