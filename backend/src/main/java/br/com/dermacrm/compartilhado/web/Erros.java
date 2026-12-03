package br.com.dermacrm.compartilhado.web;

import org.springframework.http.HttpStatus;

/**
 * Exceções de negócio que viram Problem Details (RFC 7807). Cada uma carrega o status HTTP e um
 * código estável que o frontend pode usar para escolher a mensagem.
 */
public final class Erros {

    private Erros() {
    }

    public abstract static class ErroDeNegocio extends RuntimeException {
        private final HttpStatus status;
        private final String codigo;

        protected ErroDeNegocio(HttpStatus status, String codigo, String mensagem) {
            super(mensagem);
            this.status = status;
            this.codigo = codigo;
        }

        public HttpStatus status() {
            return status;
        }

        public String codigo() {
            return codigo;
        }
    }

    /** 404. Também usado quando o recurso existe mas é de outra clínica: não revela existência. */
    public static class NaoEncontrado extends ErroDeNegocio {
        public NaoEncontrado(String recurso) {
            super(HttpStatus.NOT_FOUND, "nao-encontrado", recurso + " não encontrado");
        }
    }

    /** 409. Conflito de estado: horário ocupado, versão desatualizada, email já cadastrado. */
    public static class Conflito extends ErroDeNegocio {
        public Conflito(String codigo, String mensagem) {
            super(HttpStatus.CONFLICT, codigo, mensagem);
        }
    }

    /** 422. Regra de negócio violada com dados válidos: saldo zerado, status que não permite. */
    public static class RegraViolada extends ErroDeNegocio {
        public RegraViolada(String codigo, String mensagem) {
            super(HttpStatus.UNPROCESSABLE_CONTENT, codigo, mensagem);
        }
    }

    /** 401 explícito de fluxos de autenticação (credencial inválida, token reutilizado). */
    public static class NaoAutenticado extends ErroDeNegocio {
        public NaoAutenticado(String codigo, String mensagem) {
            super(HttpStatus.UNAUTHORIZED, codigo, mensagem);
        }
    }

    /** 423. Conta bloqueada temporariamente por tentativas de login. */
    public static class ContaBloqueada extends ErroDeNegocio {
        public ContaBloqueada() {
            super(HttpStatus.LOCKED, "conta-bloqueada", "Conta bloqueada temporariamente. Tente mais tarde.");
        }
    }

    /** 503. Integração externa fora do ar ou com o circuito aberto; nada foi criado do nosso lado. */
    public static class ServicoIndisponivel extends ErroDeNegocio {
        public ServicoIndisponivel(String codigo, String mensagem) {
            super(HttpStatus.SERVICE_UNAVAILABLE, codigo, mensagem);
        }
    }

    /** 429. Limite de requisições excedido. */
    public static class LimiteExcedido extends ErroDeNegocio {
        public LimiteExcedido() {
            super(HttpStatus.TOO_MANY_REQUESTS, "limite-excedido", "Muitas requisições. Aguarde e tente de novo.");
        }
    }
}
