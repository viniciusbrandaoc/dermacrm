package br.com.dermacrm.administracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UsuarioTest {

    private final Instant agora = Instant.parse("2026-11-26T12:00:00Z");

    @Test
    void bloqueiaNaQuintaFalhaPorQuinzeMinutos() {
        Usuario u = new Usuario("Teste", "Teste@Exemplo.com ", Set.of(Perfil.RECEPCAO), null);
        for (int i = 0; i < 4; i++) {
            assertThat(u.registrarFalha(agora)).isFalse();
        }
        assertThat(u.bloqueado(agora)).isFalse();
        assertThat(u.registrarFalha(agora)).as("a quinta bloqueia").isTrue();
        assertThat(u.bloqueado(agora)).isTrue();
        assertThat(u.bloqueado(agora.plus(Usuario.TEMPO_BLOQUEIO))).isFalse();
        assertThat(u.getEmail()).isEqualTo("teste@exemplo.com");
    }

    @Test
    void sucessoZeraAsFalhas() {
        Usuario u = new Usuario("Teste", "t@e.com", Set.of(Perfil.RECEPCAO), null);
        u.registrarFalha(agora);
        u.registrarSucesso();
        assertThat(u.getFalhasLogin()).isZero();
    }

    @Test
    void totpSoParaMedicoEAdministrador() {
        assertThat(new Usuario("A", "a@e.com", Set.of(Perfil.ADMINISTRADOR), null).exigeTotp()).isTrue();
        assertThat(new Usuario("D", "d@e.com", Set.of(Perfil.DERMATOLOGISTA), null).exigeTotp()).isTrue();
        assertThat(new Usuario("R", "r@e.com", Set.of(Perfil.RECEPCAO, Perfil.FINANCEIRO), null).exigeTotp())
                .isFalse();
    }

    @Test
    void quemJaAtivouTotpContinuaUsandoMesmoSemPerfilMedico() {
        Usuario u = new Usuario("D", "d@e.com", Set.of(Perfil.DERMATOLOGISTA), null);
        u.prepararTotp("cifrado");
        u.ativarTotp();
        u.atualizar("D", "d@e.com", Set.of(Perfil.RECEPCAO), null, true);
        assertThat(u.exigeTotp()).isTrue();
    }

    @Test
    void mesmoCodigoTotpNaoServeDuasVezes() {
        Usuario u = new Usuario("D", "d@e.com", Set.of(Perfil.DERMATOLOGISTA), null);
        assertThat(u.aceitarPassoTotp(100)).isTrue();
        assertThat(u.aceitarPassoTotp(100)).isFalse();
        assertThat(u.aceitarPassoTotp(99)).isFalse();
        assertThat(u.aceitarPassoTotp(101)).isTrue();
    }

    @Test
    void semPerfilNaoExiste() {
        assertThatThrownBy(() -> new Usuario("X", "x@e.com", Set.of(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
