package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.Sala;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaRepository extends JpaRepository<Sala, UUID> {

    List<Sala> findAllByOrderByNome();

    List<Sala> findByUnidadeIdOrderByNome(UUID unidadeId);
}
