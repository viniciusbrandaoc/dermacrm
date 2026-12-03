package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.domain.RefreshToken;
import br.com.dermacrm.administracao.domain.TokenSenha;
import br.com.dermacrm.administracao.domain.Totp;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.repository.ClinicaRepository;
import br.com.dermacrm.administracao.repository.RefreshTokenRepository;
import br.com.dermacrm.administracao.repository.TokenSenhaRepository;
import br.com.dermacrm.administracao.repository.UsuarioRepository;
import br.com.dermacrm.compartilhado.email.EnviadorDeEmail;
import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.seguranca.EmissorDeToken;
import br.com.dermacrm.compartilhado.seguranca.EmissorDeToken.TokenEmitido;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import br.com.dermacrm.compartilhado.seguranca.Permissoes;
import br.com.dermacrm.compartilhado.seguranca.PropriedadesDeSeguranca;
import br.com.dermacrm.compartilhado.seguranca.RevogacaoDeTokens;
import br.com.dermacrm.compartilhado.web.Erros;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Autenticação da seção 6.1: senha com BCrypt, segundo fator TOTP para médicos e administradores,
 * bloqueio após 5 falhas, JWT de 15 minutos e refresh de 7 dias com rotação e detecção de reuso.
 *
 * <p>Tudo aqui roda como sistema (antes do login não existe clínica no contexto). Mensagens de erro
 * nunca revelam se o email existe.
 */
@Service
public class AutenticacaoService {

    private static final Logger log = LoggerFactory.getLogger(AutenticacaoService.class);
    private static final Duration VALIDADE_DESAFIO = Duration.ofMinutes(5);
    private static final Duration VALIDADE_RECUPERACAO = Duration.ofMinutes(30);
    private static final String PREFIXO_DESAFIO = "auth:desafio:";
    private static final String EMISSOR_TOTP = "DermaCRM";

    public enum Etapa {
        CONCLUIDO, TOTP, CONFIGURAR_TOTP
    }

    public record UsuarioLogado(UUID id, String nome, String email, UUID clinicaId, String clinicaNome,
            Set<Perfil> perfis, Set<Permissao> permissoes) {
    }

    /** Resultado de uma etapa do login. {@code refresh} vai só para o cookie, nunca para o corpo. */
    public record Resultado(Etapa etapa, String desafio, String otpauthUri, String segredoTotp, TokenEmitido acesso,
            String refresh, UsuarioLogado usuario) {

        static Resultado desafio(Etapa etapa, String desafio, String uri, String segredo) {
            return new Resultado(etapa, desafio, uri, segredo, null, null, null);
        }
    }

    private final UsuarioRepository usuarios;
    private final ClinicaRepository clinicas;
    private final RefreshTokenRepository refreshTokens;
    private final TokenSenhaRepository tokensSenha;
    private final PasswordEncoder senhas;
    private final EmissorDeToken emissor;
    private final RevogacaoDeTokens revogacao;
    private final Cifrador cifrador;
    private final StringRedisTemplate redis;
    private final EnviadorDeEmail email;
    private final OperacaoDeSistema sistema;
    private final PropriedadesDeSeguranca props;
    private final Clock relogio;
    private final String hashFicticio;

    AutenticacaoService(UsuarioRepository usuarios, ClinicaRepository clinicas, RefreshTokenRepository refreshTokens,
            TokenSenhaRepository tokensSenha, PasswordEncoder senhas, EmissorDeToken emissor,
            RevogacaoDeTokens revogacao, Cifrador cifrador, StringRedisTemplate redis, EnviadorDeEmail email,
            OperacaoDeSistema sistema, PropriedadesDeSeguranca props, Clock relogio) {
        this.usuarios = usuarios;
        this.clinicas = clinicas;
        this.refreshTokens = refreshTokens;
        this.tokensSenha = tokensSenha;
        this.senhas = senhas;
        this.emissor = emissor;
        this.revogacao = revogacao;
        this.cifrador = cifrador;
        this.redis = redis;
        this.email = email;
        this.sistema = sistema;
        this.props = props;
        this.relogio = relogio;
        this.hashFicticio = senhas.encode("senha-ficticia-para-igualar-tempo");
        if (!props.totpObrigatorio()) {
            log.warn("TOTP desligado: perfil demo, não use em produção real");
        }
    }

    public Resultado entrar(String emailInformado, String senha) {
        return depoisDoCommit(sistema.comoSistema(() -> semDesfazer(() -> {
            Instant agora = relogio.instant();
            Optional<Usuario> talvez = usuarios.buscarParaLogin(emailInformado.trim());
            if (talvez.isEmpty() || talvez.get().getSenhaHash() == null || !talvez.get().isAtivo()) {
                senhas.matches(senha, hashFicticio); // mesmo custo de tempo: não revela se o email existe
                throw credenciaisInvalidas();
            }
            Usuario u = talvez.get();
            boolean senhaCerta = senhas.matches(senha, u.getSenhaHash());
            // Conta bloqueada responde igual a senha errada: não revela que o email existe.
            if (u.bloqueado(agora)) {
                throw credenciaisInvalidas();
            }
            if (!senhaCerta) {
                falhar(u, agora);
                throw credenciaisInvalidas();
            }
            if (!props.totpObrigatorio() || !u.exigeTotp()) {
                u.registrarSucesso();
                return sessaoNova(u, agora);
            }
            String desafio = criarDesafio(u.getId());
            if (u.isTotpAtivo()) {
                return Resultado.desafio(Etapa.TOTP, desafio, null, null);
            }
            String segredo = Totp.novoSegredo();
            u.prepararTotp(cifrador.cifrar(segredo));
            return Resultado.desafio(Etapa.CONFIGURAR_TOTP, desafio, Totp.uri(EMISSOR_TOTP, u.getEmail(), segredo),
                    segredo);
        })));
    }

    /** Segundo passo: código do app autenticador. Também conclui a configuração do TOTP. */
    public Resultado confirmarTotp(String desafio, String codigo) {
        return depoisDoCommit(sistema.comoSistema(() -> semDesfazer(() -> {
            Instant agora = relogio.instant();
            String chave = PREFIXO_DESAFIO + Segredos.hash(desafio);
            String idUsuario = redis.opsForValue().get(chave);
            if (idUsuario == null) {
                throw new Erros.NaoAutenticado("desafio-invalido", "Sessão de login expirada. Entre de novo.");
            }
            Usuario u = usuarios.buscarPorIdParaLogin(UUID.fromString(idUsuario)).orElseThrow(
                    this::credenciaisInvalidas);
            if (u.bloqueado(agora)) {
                redis.delete(chave);
                throw credenciaisInvalidas();
            }
            OptionalLong passo = u.getTotpSegredoCifrado() == null
                    ? OptionalLong.empty()
                    : Totp.verificar(cifrador.decifrar(u.getTotpSegredoCifrado()), codigo, agora);
            if (passo.isEmpty() || !u.aceitarPassoTotp(passo.getAsLong())) {
                falhar(u, agora);
                throw new Erros.NaoAutenticado("codigo-invalido", "Código inválido.");
            }
            redis.delete(chave);
            u.ativarTotp();
            u.registrarSucesso();
            return sessaoNova(u, agora);
        })));
    }

    /** Troca o refresh por um novo (rotação). Reuso de um já trocado revoga a família inteira. */
    public Resultado renovar(String refreshBruto) {
        if (refreshBruto == null || refreshBruto.isBlank()) {
            throw refreshInvalido();
        }
        Resultado r = sistema.comoSistema(() -> {
            Instant agora = relogio.instant();
            RefreshToken atual = refreshTokens.findByHash(Segredos.hash(refreshBruto)).orElse(null);
            if (atual == null) {
                return null;
            }
            if (atual.reutilizado()) {
                refreshTokens.revogarFamilia(atual.getFamiliaId(), agora);
                log.warn("Reuso de refresh token detectado; família revogada");
                return null;
            }
            if (!atual.utilizavel(agora)) {
                return null;
            }
            Usuario u = usuarios.findById(atual.getUsuarioId()).filter(Usuario::isAtivo).orElse(null);
            if (u == null) {
                atual.revogar(agora);
                return null;
            }
            atual.marcarUsado(agora);
            return sessao(u, atual.getFamiliaId(), agora);
        });
        if (r == null) {
            throw refreshInvalido();
        }
        return r;
    }

    /** Revoga o refresh (e a família) e põe o token de acesso na lista de revogados até expirar. */
    public void sair(String refreshBruto, String jti, Instant expiraAcesso) {
        if (jti != null && expiraAcesso != null) {
            revogacao.revogar(jti, expiraAcesso);
        }
        if (refreshBruto != null && !refreshBruto.isBlank()) {
            sistema.comoSistema(() -> {
                refreshTokens.findByHash(Segredos.hash(refreshBruto))
                        .ifPresent(t -> refreshTokens.revogarFamilia(t.getFamiliaId(), relogio.instant()));
                return null;
            });
        }
    }

    /** Sempre responde igual, exista ou não o email. Se existir e estiver ativo, envia o link. */
    public void esqueciSenha(String emailInformado) {
        sistema.comoSistema(() -> {
            usuarios.findByEmailIgnoreCase(emailInformado.trim()).filter(Usuario::isAtivo).ifPresent(u -> {
                String bruto = Segredos.novo();
                tokensSenha.save(new TokenSenha(u.getId(), Segredos.hash(bruto), TokenSenha.Tipo.RECUPERACAO,
                        relogio.instant().plus(VALIDADE_RECUPERACAO)));
                email.enviar(u.getEmail(), "DermaCRM: redefinição de senha",
                        "Olá, " + u.getNome()
                                + ".\n\nPara criar uma nova senha, abra o link abaixo em até 30 minutos:\n"
                                + props.urlFrontend() + "/redefinir-senha?token=" + bruto
                                + "\n\nSe você não pediu, ignore este email.");
            });
            return null;
        });
    }

    /** Define a senha por um link de convite ou recuperação. Encerra todas as sessões do usuário. */
    public void redefinirSenha(String tokenBruto, String novaSenha) {
        sistema.comoSistema(() -> {
            Instant agora = relogio.instant();
            TokenSenha t = tokensSenha.findByHash(Segredos.hash(tokenBruto))
                    .filter(x -> x.utilizavel(agora))
                    .orElseThrow(() -> new Erros.RegraViolada("link-invalido", "Link inválido ou expirado."));
            Usuario u = usuarios.findById(t.getUsuarioId()).orElseThrow(() -> new Erros.NaoEncontrado("Usuário"));
            t.usar(agora);
            u.definirSenha(senhas.encode(novaSenha));
            refreshTokens.revogarDoUsuario(u.getId(), agora);
            return null;
        });
    }

    /** Usado pelo cadastro de usuários: cria o link de convite e envia por email. */
    void enviarConvite(Usuario u) {
        String bruto = Segredos.novo();
        tokensSenha.save(new TokenSenha(u.getId(), Segredos.hash(bruto), TokenSenha.Tipo.CONVITE,
                relogio.instant().plus(Duration.ofDays(7))));
        email.enviar(u.getEmail(), "DermaCRM: seu acesso", "Olá, " + u.getNome()
                + ".\n\nVocê recebeu acesso ao DermaCRM. Defina sua senha em até 7 dias pelo link:\n"
                + props.urlFrontend() + "/redefinir-senha?token=" + bruto);
    }

    public UsuarioLogado usuarioLogado(Usuario u) {
        String clinicaNome = clinicas.findById(u.getClinicaId()).map(c -> c.getNome()).orElse("");
        return new UsuarioLogado(u.getId(), u.getNome(), u.getEmail(), u.getClinicaId(), clinicaNome, u.getPerfis(),
                Permissoes.de(u.getPerfis()));
    }

    /**
     * Erro de negócio dentro da transação vira valor de retorno: a transação confirma o que mudou
     * (contador de falhas, bloqueio) e o erro é lançado só depois do commit.
     */
    private static Object semDesfazer(java.util.function.Supplier<Resultado> bloco) {
        try {
            return bloco.get();
        } catch (Erros.ErroDeNegocio e) {
            return e;
        }
    }

    private static Resultado depoisDoCommit(Object r) {
        if (r instanceof Erros.ErroDeNegocio e) {
            throw e;
        }
        return (Resultado) r;
    }

    /** Conta a falha; se ela bloqueou a conta agora, avisa o dono por email. */
    private void falhar(Usuario u, Instant agora) {
        log.warn("Falha de login para {}", Mascara.email(u.getEmail()));
        if (u.registrarFalha(agora)) {
            email.enviar(u.getEmail(), "DermaCRM: acesso bloqueado temporariamente", "Olá, " + u.getNome()
                    + ".\n\nHouve 5 tentativas de acesso sem sucesso na sua conta e ela ficou bloqueada por 15 minutos."
                    + "\nSe não foi você, troque sua senha em " + props.urlFrontend() + "/esqueci-senha.");
        }
    }

    private Resultado sessaoNova(Usuario u, Instant agora) {
        return sessao(u, UUID.randomUUID(), agora);
    }

    private Resultado sessao(Usuario u, UUID familia, Instant agora) {
        String bruto = Segredos.novo();
        refreshTokens
                .save(new RefreshToken(u.getId(), familia, Segredos.hash(bruto), agora.plus(props.duracaoRefresh())));
        TokenEmitido acesso = emissor.emitir(u.getId(), u.getClinicaId(), u.getEmail(), u.getPerfis());
        return new Resultado(Etapa.CONCLUIDO, null, null, null, acesso, bruto, usuarioLogado(u));
    }

    private String criarDesafio(UUID usuarioId) {
        String bruto = Segredos.novo();
        redis.opsForValue().set(PREFIXO_DESAFIO + Segredos.hash(bruto), usuarioId.toString(), VALIDADE_DESAFIO);
        return bruto;
    }

    private Erros.NaoAutenticado credenciaisInvalidas() {
        return new Erros.NaoAutenticado("credenciais-invalidas", "Email ou senha inválidos.");
    }

    private Erros.NaoAutenticado refreshInvalido() {
        return new Erros.NaoAutenticado("sessao-expirada", "Sessão expirada. Entre de novo.");
    }
}
