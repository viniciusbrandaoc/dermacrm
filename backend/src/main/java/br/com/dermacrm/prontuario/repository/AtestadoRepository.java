package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Atestado;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtestadoRepository extends JpaRepository<Atestado, UUID> {

    List<Atestado> findByPacienteIdOrderByEmitidoEmDesc(UUID pacienteId);
}
