package br.com.dermacrm.compartilhado.auditoria.repository;

import br.com.dermacrm.compartilhado.auditoria.LogAcesso;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LogAcessoRepository extends JpaRepository<LogAcesso, UUID> {

    @Query("""
            select l from LogAcesso l
            where (:pacienteId is null or l.pacienteId = :pacienteId)
              and (:usuarioId is null or l.usuarioId = :usuarioId)
              and l.criadoEm >= :de and l.criadoEm < :ate
            order by l.criadoEm desc
            """)
    Page<LogAcesso> buscar(UUID pacienteId, UUID usuarioId, Instant de, Instant ate, Pageable pagina);
}
