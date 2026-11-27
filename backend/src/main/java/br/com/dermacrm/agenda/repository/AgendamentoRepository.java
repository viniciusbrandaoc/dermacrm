package br.com.dermacrm.agenda.repository;

import br.com.dermacrm.agenda.domain.Agendamento;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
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
