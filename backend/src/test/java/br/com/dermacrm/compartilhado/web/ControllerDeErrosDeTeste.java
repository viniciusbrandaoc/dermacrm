package br.com.dermacrm.compartilhado.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Só existe nos testes: lança cada tipo de erro para conferir o Problem Details. */
@RestController
public class ControllerDeErrosDeTeste {

    public record Entrada(@NotBlank String nome) {
    }

    @GetMapping("/teste/erros/{tipo}")
    public String lanca(@PathVariable String tipo) {
        throw switch (tipo) {
            case "404" -> new Erros.NaoEncontrado("Sala");
            case "409" -> new Erros.Conflito("horario-ocupado", "Horário ocupado");
            case "422" -> new Erros.RegraViolada("saldo-zerado", "Pacote sem saldo");
            case "401" -> new Erros.NaoAutenticado("credencial-invalida", "Credencial inválida");
            case "423" -> new Erros.ContaBloqueada();
            case "429" -> new Erros.LimiteExcedido();
            case "403" -> new AccessDeniedException("negado");
            case "integridade" -> new org.springframework.dao.DataIntegrityViolationException("uq_sala_nome");
            case "versao" -> new ObjectOptimisticLockingFailureException(Object.class, "id");
            default -> new IllegalStateException("detalhe interno que não pode vazar");
        };
    }

    @PostMapping("/teste/erros/validacao")
    public String valida(@Valid @RequestBody Entrada e) {
        return e.nome();
    }
}
