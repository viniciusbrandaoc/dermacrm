package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.ParametroClinica;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroClinicaRepository extends JpaRepository<ParametroClinica, UUID> {

    Optional<ParametroClinica> findByChave(String chave);

    List<ParametroClinica> findAll();
}
