package br.com.dermacrm.relacionamento.repository;

import br.com.dermacrm.relacionamento.domain.NpsResposta;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NpsRepository extends JpaRepository<NpsResposta, UUID> {

    @Query("select n from NpsResposta n order by n.criadoEm desc")
    List<NpsResposta> recentes(Pageable limite);

    @Query("select n from NpsResposta n where n.pacienteId = :pacienteId order by n.criadoEm desc")
    List<NpsResposta> doPaciente(UUID pacienteId);

    /** Média das notas da clínica atual; nula sem respostas. */
    @Query("select avg(n.nota) from NpsResposta n")
    Double media();
}
