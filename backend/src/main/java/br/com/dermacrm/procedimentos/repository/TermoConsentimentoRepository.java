package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.TermoConsentimento;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TermoConsentimentoRepository extends JpaRepository<TermoConsentimento, UUID> {

    @Query("select t from TermoConsentimento t where t.pacienteId = :pacienteId order by t.assinadoEm desc")
    List<TermoConsentimento> doPaciente(UUID pacienteId);
}
