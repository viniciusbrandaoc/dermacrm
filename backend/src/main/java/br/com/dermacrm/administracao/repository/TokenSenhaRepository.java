package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.TokenSenha;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface TokenSenhaRepository extends JpaRepository<TokenSenha, UUID> {

    /** Trava a linha: dois usos simultâneos do mesmo token não geram dois resultados. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenSenha> findByHash(String hash);
}
