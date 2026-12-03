package br.com.dermacrm.agenda.repository;

import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AgendamentoRepository extends JpaRepository<Agendamento, UUID> {

    @Query("""
            select a from Agendamento a
            where a.inicio < :fim and a.fim > :inicio
              and (:profissionalId is null or a.profissionalId = :profissionalId)
              and (:salaId is null or a.salaId = :salaId)
              and (:equipamentoId is null or a.equipamentoId = :equipamentoId)
            order by a.inicio
            """)
    List<Agendamento> noPeriodo(Instant inicio, Instant fim, UUID profissionalId, UUID salaId, UUID equipamentoId);

    /** Agendamentos cujo início cai em [de, ate): base dos indicadores do painel. */
    @Query("select a from Agendamento a where a.inicio >= :de and a.inicio < :ate")
    List<Agendamento> comInicioNoPeriodo(Instant de, Instant ate);

    /** Agendamentos nos status dados cujo início cai em (depois, ate]: candidatos a lembrete. */
    @Query("""
            select a from Agendamento a
            where a.status in :status and a.inicio > :depois and a.inicio <= :ate
            order by a.inicio
            """)
    List<Agendamento> comInicioEntre(Collection<StatusAgendamento> status, Instant depois, Instant ate);

    /** Do mais recente para o mais antigo; o limite vem do {@code Pageable}. */
    @Query("select a from Agendamento a where a.pacienteId = :pacienteId order by a.inicio desc")
    List<Agendamento> doPaciente(UUID pacienteId, Pageable limite);

    /**
     * Registra o lembrete como emitido. Devolve 1 se foi este chamador que registrou e 0 se já existia (outra
     * execução ou instância): só quem recebe 1 publica o evento.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into lembrete_emitido (id, clinica_id, agendamento_id, antecedencia_horas, horario_alvo, emitido_em)
            values (:id, :clinicaId, :agendamentoId, :antecedenciaHoras, :horarioAlvo, :emitidoEm)
            on conflict (agendamento_id, antecedencia_horas, horario_alvo) do nothing
            """)
    int registrarLembrete(UUID id, UUID clinicaId, UUID agendamentoId, int antecedenciaHoras, Instant horarioAlvo,
            Instant emitidoEm);

    /** Agendamentos ativos que se sobrepõem ao período, ignorando o próprio (na alteração). */
    @Query("""
            select a from Agendamento a
            where a.id <> :ignorar
              and a.status not in (br.com.dermacrm.agenda.domain.StatusAgendamento.CANCELADO,
                                   br.com.dermacrm.agenda.domain.StatusAgendamento.FALTOU)
              and a.inicio < :fim and a.fim > :inicio
              and (a.profissionalId = :profissionalId or a.salaId = :salaId
                   or (:equipamentoId is not null and a.equipamentoId = :equipamentoId))
            """)
    List<Agendamento> conflitos(UUID ignorar, Instant inicio, Instant fim, UUID profissionalId, UUID salaId,
            UUID equipamentoId);
}
