package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Anamnese;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnamneseRepository extends JpaRepository<Anamnese, UUID> {

    Optional<Anamnese> findByPacienteId(UUID pacienteId);
}
