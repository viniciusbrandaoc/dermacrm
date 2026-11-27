package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.Clinica;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClinicaRepository extends JpaRepository<Clinica, UUID> {
}
