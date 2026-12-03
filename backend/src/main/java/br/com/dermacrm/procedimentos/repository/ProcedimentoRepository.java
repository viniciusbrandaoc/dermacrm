package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.Procedimento;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProcedimentoRepository extends JpaRepository<Procedimento, UUID> {

    @Query("select p from Procedimento p where p.ativo = true or :inativos = true order by p.nome")
    List<Procedimento> listar(boolean inativos);

    @Query("select count(p) > 0 from Procedimento p where lower(p.nome) = lower(:nome) and p.id <> :ignorar")
    boolean nomeEmUso(String nome, UUID ignorar);
}
