package br.com.dermacrm.procedimentos;

import java.time.Instant;
import java.util.UUID;

/**
 * API pública de procedimentos para a agenda. Tudo roda na transação de quem chama: se a reserva da
 * sessão falhar, o agendamento inteiro é desfeito.
 */
public interface ProcedimentosApi {

    /** Dados que a agenda informa quando um atendimento de procedimento é realizado. */
    record Realizacao(UUID agendamentoId, UUID clinicaId, UUID pacienteId, UUID profissionalId, UUID procedimentoId,
            UUID pacoteId, Instant realizadoEm) {
    }

    /** 422 se o procedimento não existe nesta clínica ou está desativado. */
    void exigirProcedimentoAtivo(UUID procedimentoId);

    /**
     * Separa uma sessão do pacote para o agendamento. Devolve o procedimento do pacote. 422 se o pacote não é do
     * paciente, está cancelado, vencido na data do atendimento ou sem saldo ({@code saldo-zerado}).
     */
    UUID reservarSessao(UUID pacoteId, UUID pacienteId, UUID agendamentoId, Instant inicio);

    /** Remarcação: 422 se o pacote foi cancelado ou vence antes do novo horário. Não mexe no saldo. */
    void exigirPacoteValidoEm(UUID pacoteId, Instant inicio);

    /** Cancelamento ou falta: o saldo volta. Não faz nada se a sessão já foi consumida ou nunca existiu. */
    void devolverSessao(UUID agendamentoId);

    /** Atendimento realizado: baixa a sessão de vez (se houver) e publica {@link ProcedimentoRealizado}. */
    void registrarRealizacao(Realizacao realizacao);
}
