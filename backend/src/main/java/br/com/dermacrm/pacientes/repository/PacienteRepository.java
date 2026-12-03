package br.com.dermacrm.pacientes.repository;

import br.com.dermacrm.pacientes.domain.Paciente;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PacienteRepository extends JpaRepository<Paciente, UUID> {

    @Query("""
            select p from Paciente p
            where (:termo = '' or lower(p.nome) like :termo or lower(p.nomeSocial) like :termo)
              and (:telefone = '' or p.telefoneDigitos like :telefone)
              and (:cpfHash = '' or p.cpfHash = :cpfHash)
              and (:incluirInativos = true or p.ativo = true)
            order by lower(p.nome)
            """)
    Page<Paciente> buscar(String termo, String telefone, String cpfHash, boolean incluirInativos, Pageable pagina);

    @Query("""
            select p from Paciente p
            where p.ativo = true and extract(month from p.dataNascimento) = :mes
            order by extract(day from p.dataNascimento), lower(p.nome)
            """)
    List<Paciente> aniversariantesDoMes(int mes);

    boolean existsByCpfHashAndIdNot(String cpfHash, UUID id);
}
