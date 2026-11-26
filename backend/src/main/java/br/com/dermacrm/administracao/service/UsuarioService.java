package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.domain.DadosProfissionais;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.repository.RefreshTokenRepository;
import br.com.dermacrm.administracao.repository.UsuarioRepository;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.compartilhado.seguranca.RevogacaoDeTokens;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro de usuários pela administração da clínica. Senha nunca passa pelo administrador. */
@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final AutenticacaoService autenticacao;
    private final OperacaoDeSistema sistema;
    private final Clock relogio;
    private final RevogacaoDeTokens revogacao;

    UsuarioService(UsuarioRepository usuarios, RefreshTokenRepository refreshTokens, AutenticacaoService autenticacao,
            OperacaoDeSistema sistema, Clock relogio, RevogacaoDeTokens revogacao) {
        this.usuarios = usuarios;
        this.refreshTokens = refreshTokens;
        this.autenticacao = autenticacao;
        this.sistema = sistema;
        this.relogio = relogio;
        this.revogacao = revogacao;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNome();
    }

    @Transactional(readOnly = true)
    public Usuario obter(UUID id) {
        return usuarios.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Usuário"));
    }

    @Transactional(readOnly = true)
    public Usuario atual() {
        return obter(UsuarioAtual.obrigatorio().id());
    }

    /** Cria sem senha e envia convite por email; o usuário define a própria senha pelo link. */
    public Usuario criar(String nome, String email, Set<Perfil> perfis, DadosProfissionais profissional) {
        exigirEmailLivre(email, new UUID(0, 0));
        Usuario u = usuarios.save(new Usuario(nome, email, perfis, profissional));
        autenticacao.enviarConvite(u);
        return u;
    }

    public Usuario atualizar(UUID id, String nome, String email, Set<Perfil> perfis, DadosProfissionais profissional,
            boolean ativo) {
        Usuario u = obter(id);
        UsuarioAtual eu = UsuarioAtual.obrigatorio();
        if (eu.id().equals(id) && (!ativo || !perfis.contains(Perfil.ADMINISTRADOR))) {
            throw new Erros.RegraViolada("auto-bloqueio",
                    "Você não pode desativar a própria conta nem tirar seu perfil de administrador.");
        }
        exigirEmailLivre(email, id);
        boolean perdeuAcesso = !ativo || !perfis.containsAll(u.getPerfis());
        u.atualizar(nome, email, perfis, profissional, ativo);
        if (perdeuAcesso) {
            // Perdeu perfil ou foi desativado: derruba as sessões e os tokens já emitidos na hora.
            refreshTokens.revogarDoUsuario(id, relogio.instant());
            revogacao.revogarUsuario(id);
        }
        return u;
    }

    /** Celular perdido: o usuário configura o TOTP de novo no próximo login. */
    public void redefinirTotp(UUID id) {
        obter(id).redefinirTotp();
        refreshTokens.revogarDoUsuario(id, relogio.instant());
        revogacao.revogarUsuario(id);
    }

    public void reenviarConvite(UUID id) {
        Usuario u = obter(id);
        if (u.getSenhaHash() != null) {
            throw new Erros.RegraViolada("ja-ativo", "Este usuário já definiu a senha.");
        }
        autenticacao.enviarConvite(u);
    }

    /** Email é login: único no sistema inteiro, então a checagem olha todas as clínicas. */
    private void exigirEmailLivre(String email, UUID id) {
        boolean emUso = sistema.comoSistema(() -> usuarios.existsByEmailIgnoreCaseAndIdNot(email.trim(), id));
        if (emUso) {
            throw new Erros.Conflito("email-em-uso", "Este email já está em uso.");
        }
    }
}
