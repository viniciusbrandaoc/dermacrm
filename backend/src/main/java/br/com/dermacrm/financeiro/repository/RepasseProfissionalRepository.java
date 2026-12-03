package br.com.dermacrm.financeiro.repository;

import br.com.dermacrm.financeiro.domain.RepasseProfissional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepasseProfissionalRepository extends JpaRepository<RepasseProfissional, UUID> {

    Optional<RepasseProfissional> findByProfissionalId(UUID profissionalId);

    List<RepasseProfissional> findAll();
}
