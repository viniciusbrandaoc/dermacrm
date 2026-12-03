package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Laudo;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LaudoRepository extends JpaRepository<Laudo, UUID> {

    List<Laudo> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);
}
