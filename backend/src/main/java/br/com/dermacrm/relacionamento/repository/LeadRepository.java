package br.com.dermacrm.relacionamento.repository;

import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LeadRepository extends JpaRepository<Lead, UUID> {

    /** Sem status, todos; do mais recente para o mais antigo. */
    @Query("select l from Lead l where :status is null or l.status = :status order by l.criadoEm desc")
    List<Lead> porStatus(StatusLead status);

    @Query("select count(l) from Lead l where l.criadoEm >= :de and l.criadoEm < :ate")
    long criadosNoPeriodo(Instant de, Instant ate);

    @Query("select count(l) from Lead l where l.criadoEm >= :de and l.criadoEm < :ate and l.status = :status")
    long criadosNoPeriodoComStatus(Instant de, Instant ate, StatusLead status);
}
