package br.com.dermacrm.prontuario.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EvolucaoTest {

    final UUID autor = UUID.randomUUID();
    final UUID outro = UUID.randomUUID();

    Evolucao nova() {
        return new Evolucao(UUID.randomUUID(), null, autor, new Evolucao.Conteudo("Manchas no rosto", null, "l81.1",
                "Melasma", "Fotoproteção", "Protetor FPS 50"));
    }

    @Test
    void cidENormalizadoEValidado() {
        assertThat(nova().getHipoteseCid()).isEqualTo("L81.1");
        assertThatThrownBy(() -> new Evolucao(UUID.randomUUID(), null, autor, new Evolucao.Conteudo("x", null,
                "melasma", null, null, null))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void soOAutorEditaAssinaOuInvalida() {
        Evolucao e = nova();
        var c = new Evolucao.Conteudo("Outra", null, null, null, null, null);
        assertThatThrownBy(() -> e.alterar(outro, c)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> e.assinar(outro)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> e.invalidar(outro, "erro")).isInstanceOf(IllegalStateException.class);
        e.alterar(autor, c);
        assertThat(e.getQueixa()).isEqualTo("Outra");
    }

    @Test
    void assinadaNaoMudaEInvalidarExigeMotivo() {
        Evolucao e = nova();
        e.assinar(autor);
        assertThat(e.getStatus()).isEqualTo(StatusEvolucao.ASSINADA);
        assertThat(e.getAssinadaEm()).isNotNull();
        assertThatThrownBy(() -> e.alterar(autor, new Evolucao.Conteudo("x", null, null, null, null, null)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> e.assinar(autor)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> e.invalidar(autor, "  ")).isInstanceOf(IllegalArgumentException.class);
        e.invalidar(autor, "Paciente errado");
        assertThat(e.getStatus()).isEqualTo(StatusEvolucao.INVALIDADA);
        assertThatThrownBy(() -> e.invalidar(autor, "de novo")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void naoAssinaEvolucaoVazia() {
        Evolucao e = new Evolucao(UUID.randomUUID(), null, autor, new Evolucao.Conteudo(null, " ", null, null, null,
                "Só prescrição"));
        assertThatThrownBy(() -> e.assinar(autor)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void lesaoForaDaFiguraERecusada() {
        assertThatThrownBy(() -> new Lesao(UUID.randomUUID(), Vista.FRENTE, java.math.BigDecimal.valueOf(101),
                java.math.BigDecimal.ONE, "Braço", null)).isInstanceOf(IllegalArgumentException.class);
    }
}
