package br.com.dermacrm.agenda;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** API pública da agenda para os outros módulos. */
public interface AgendaApi {

    /** Verdadeiro se o agendamento existe na clínica atual e é deste paciente. */
    boolean agendamentoDoPaciente(UUID agendamentoId, UUID pacienteId);

    /** Confirma o agendamento (resposta do paciente). Status que não permite vira {@code RegraViolada}. */
    void confirmar(UUID agendamentoId);

    /** Cancela o agendamento a pedido do paciente e publica {@link AgendamentoCancelado}. */
    void cancelarPeloPaciente(UUID agendamentoId);

    /**
     * Totais agregados dos agendamentos cujo início cai em [de, ate), sem dados individuais. Com
     * {@code salaIds} só entram agendamentos dessas salas ({@code null} = todas as salas).
     *
     * @param total todos os agendamentos do recorte, inclusive cancelados
     * @param realizados status REALIZADO
     * @param faltas status FALTOU
     * @param pacientesAtendidos pacientes distintos com ao menos 1 atendimento realizado
     * @param pacientesRecorrentes pacientes distintos com 2 ou mais atendimentos realizados
     * @param ativosPorDia agendamentos que não foram cancelados, por dia do fuso informado
     */
    record Indicadores(long total, long realizados, long faltas, long pacientesAtendidos, long pacientesRecorrentes,
            Map<LocalDate, Long> ativosPorDia) {
    }

    Indicadores indicadores(Instant de, Instant ate, Set<UUID> salaIds, ZoneId fuso);

    /**
     * Exportação dos dados do titular (LGPD art. 18): seções nomeadas com as linhas do paciente na clínica atual,
     * sem arquivos binários.
     */
    Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId);
}
