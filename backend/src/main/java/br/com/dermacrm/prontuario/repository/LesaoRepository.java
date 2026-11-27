package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Lesao;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LesaoRepository extends JpaRepository<Lesao, UUID> {

    List<Lesao> findByPacienteIdOrderByCriadoEm(UUID pacienteId);
}
