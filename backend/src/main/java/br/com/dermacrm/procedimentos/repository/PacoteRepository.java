package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.Pacote;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PacoteRepository extends JpaRepository<Pacote, UUID> {

    @Query("select p from Pacote p where p.pacienteId = :pacienteId order by p.criadoEm desc")
    List<Pacote> doPaciente(UUID pacienteId);

    /** Trava a linha até o fim da transação: reservas simultâneas do mesmo pacote entram em fila. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pacote p where p.id = :id")
    Optional<Pacote> travar(UUID id);
}
