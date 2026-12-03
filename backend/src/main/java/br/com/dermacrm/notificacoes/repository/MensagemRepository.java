package br.com.dermacrm.notificacoes.repository;

import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MensagemRepository extends JpaRepository<MensagemEnviada, UUID> {

    /** Sem status, todas; as mais recentes primeiro (o limite vem do {@code Pageable}). */
    @Query("select m from MensagemEnviada m where :status is null or m.status = :status order by m.criadoEm desc")
    List<MensagemEnviada> recentes(MensagemEnviada.Status status, Pageable limite);

    @Query("select m from MensagemEnviada m where m.pacienteId = :pacienteId order by m.criadoEm desc")
    List<MensagemEnviada> doPaciente(UUID pacienteId);

    @Query("select count(m) from MensagemEnviada m where m.agendamentoId = :agendamentoId and m.tipo = :tipo")
    long contarDoAgendamento(UUID agendamentoId, MensagemEnviada.Tipo tipo);

    /**
     * Marca o evento como processado. Devolve 1 se foi este chamador e 0 se já estava marcado: só quem
     * recebe 1 gera mensagens, então entrega repetida do mesmo evento não duplica nada.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into evento_processado (id, clinica_id, processado_em)
            values (:id, :clinicaId, :em)
            on conflict (id) do nothing
            """)
    int registrarEvento(String id, UUID clinicaId, Instant em);
}
