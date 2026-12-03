package br.com.dermacrm.relacionamento.repository;

import br.com.dermacrm.relacionamento.domain.RegraDeRetorno;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RegraDeRetornoRepository extends JpaRepository<RegraDeRetorno, UUID> {

    @Query("select r from RegraDeRetorno r where r.excluidaEm is null order by r.criadoEm desc")
    List<RegraDeRetorno> vigentes();

    @Query("select r from RegraDeRetorno r where r.excluidaEm is null and r.ativa = true and r.procedimentoId = :procedimentoId")
    List<RegraDeRetorno> ativasDoProcedimento(UUID procedimentoId);
}
