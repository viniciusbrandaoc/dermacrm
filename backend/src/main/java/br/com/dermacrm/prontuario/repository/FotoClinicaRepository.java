package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.FotoClinica;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FotoClinicaRepository extends JpaRepository<FotoClinica, UUID> {

    List<FotoClinica> findByLesaoIdOrderByTiradaEmAscCriadoEmAsc(UUID lesaoId);

    List<FotoClinica> findByPacienteId(UUID pacienteId);

    /** Chaves do bucket (foto e miniatura) registradas na clínica atual. */
    @Query("select f.chave from FotoClinica f union select f.chaveMiniatura from FotoClinica f")
    List<String> chavesRegistradas();
}
