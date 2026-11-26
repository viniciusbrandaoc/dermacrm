package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.TokenSenha;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenSenhaRepository extends JpaRepository<TokenSenha, UUID> {

    Optional<TokenSenha> findByHash(String hash);
}
