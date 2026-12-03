package br.com.dermacrm.compartilhado.web;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte toda exceção em Problem Details com o identificador de correlação. Mensagens internas
 * nunca vão para o cliente; erro inesperado vira 500 genérico e é logado sem dado sensível.
 */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);
    private static final String BASE_TIPO = "https://dermacrm.local/erros/";

    @ExceptionHandler(Erros.ErroDeNegocio.class)
    ProblemDetail negocio(Erros.ErroDeNegocio e) {
        return problema(e.status(), e.codigo(), e.getMessage());
    }

    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    ProblemDetail negado(RuntimeException e) {
        return problema(HttpStatus.FORBIDDEN, "acesso-negado", "Seu perfil não tem permissão para esta ação.");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail versao(ObjectOptimisticLockingFailureException e) {
        return problema(
                HttpStatus.CONFLICT, "versao-desatualizada", "O registro foi alterado por outra pessoa. Recarregue.");
    }

    /** Deadlock ou trava não obtida entre transações concorrentes: o cliente pode tentar de novo. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ProblemDetail concorrencia(PessimisticLockingFailureException e) {
        log.warn("Conflito de concorrência: {}", e.getClass().getSimpleName());
        return problema(HttpStatus.CONFLICT, "conflito-concorrente",
                "Outra operação usou este registro agora. Tente de novo.");
    }

    /** Restrição do banco (nome repetido, por exemplo) é conflito do cliente, não erro do servidor. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return problema(HttpStatus.CONFLICT, "conflito-de-dados", "Já existe um registro com estes dados.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        log.error("Erro inesperado: {}", e.getClass().getName(), e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "erro-interno", "Erro inesperado. Tente novamente.");
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "dados-invalidos", "Há campos inválidos.");
        List<Map<String, String>> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> Map.of(
                        "campo", f.getField(), "mensagem", f.getDefaultMessage() == null ? "" : f.getDefaultMessage()))
                .toList();
        p.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(p);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail p) {
            completar(p, null);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    public static ProblemDetail problema(HttpStatus status, String codigo, String mensagem) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, mensagem);
        p.setTitle(status.getReasonPhrase());
        completar(p, codigo);
        return p;
    }

    private static void completar(ProblemDetail p, @Nullable String codigo) {
        if (codigo != null) {
            p.setType(URI.create(BASE_TIPO + codigo));
            p.setProperty("codigo", codigo);
        }
        p.setProperty("correlacaoId", FiltroCorrelacao.atual());
    }
}
