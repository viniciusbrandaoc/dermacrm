package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.SessaoPacote;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessaoPacoteRepository extends JpaRepository<SessaoPacote, UUID> {

    Optional<SessaoPacote> findByAgendamentoId(UUID agendamentoId);
}
