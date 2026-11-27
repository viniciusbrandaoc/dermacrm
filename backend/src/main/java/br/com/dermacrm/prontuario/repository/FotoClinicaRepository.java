package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.FotoClinica;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoClinicaRepository extends JpaRepository<FotoClinica, UUID> {

    List<FotoClinica> findByLesaoIdOrderByTiradaEmAscCriadoEmAsc(UUID lesaoId);

    List<FotoClinica> findByPacienteId(UUID pacienteId);
}
