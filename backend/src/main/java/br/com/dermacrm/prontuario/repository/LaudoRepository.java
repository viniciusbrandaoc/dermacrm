package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Laudo;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LaudoRepository extends JpaRepository<Laudo, UUID> {

    List<Laudo> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);

    /** Chaves do bucket registradas na clínica atual. */
    @Query("select l.chave from Laudo l")
    List<String> chavesRegistradas();
}
