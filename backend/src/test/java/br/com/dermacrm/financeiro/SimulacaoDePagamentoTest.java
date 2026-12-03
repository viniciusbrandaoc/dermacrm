package br.com.dermacrm.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import br.com.dermacrm.compartilhado.seguranca.Permissoes;
import br.com.dermacrm.financeiro.controller.SimulacaoDePagamentoController;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;

/** A rota de simulação só existe em demo e local e exige FINANCEIRO_EDITAR: recepção leva 403. */
class SimulacaoDePagamentoTest {

    @Test
    void soExisteEmDemoELocal() {
        Profile perfil = SimulacaoDePagamentoController.class.getAnnotation(Profile.class);
        assertThat(perfil.value()).containsExactlyInAnyOrder("demo", "local");
    }

    @Test
    void exigeFinanceiroEditarEARecepcaoNaoTem() {
        Method m = Arrays.stream(SimulacaoDePagamentoController.class.getDeclaredMethods()).filter(x -> x
                .getName().equals("simularPagamento")).findFirst().orElseThrow();
        assertThat(m.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('FINANCEIRO_EDITAR')");
        assertThat(Permissoes.de(Perfil.RECEPCAO)).doesNotContain(Permissao.FINANCEIRO_EDITAR);
        assertThat(Permissoes.de(Perfil.FINANCEIRO)).contains(Permissao.FINANCEIRO_EDITAR);
    }
}
