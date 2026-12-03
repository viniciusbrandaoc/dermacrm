package br.com.dermacrm.relacionamento.repository;

import br.com.dermacrm.relacionamento.domain.RetornoProgramado;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RetornoProgramadoRepository extends JpaRepository<RetornoProgramado, UUID> {

    @Query("select r from RetornoProgramado r order by r.dataPrevista desc, r.criadoEm desc")
    List<RetornoProgramado> recentes(Pageable limite);

    @Query("select r from RetornoProgramado r where r.status = 'PROGRAMADO' and r.dataPrevista <= :hoje order by r.dataPrevista")
    List<RetornoProgramado> devidos(LocalDate hoje);

    boolean existsByAgendamentoIdAndRegraId(UUID agendamentoId, UUID regraId);
}
