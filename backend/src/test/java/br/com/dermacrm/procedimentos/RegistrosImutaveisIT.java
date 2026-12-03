package br.com.dermacrm.procedimentos;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Termo assinado e produto aplicado: o banco recusa UPDATE, DELETE e TRUNCATE, mesmo por JDBC. */
@TesteDeIntegracao
class RegistrosImutaveisIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void bancoRecusaAlterarApagarOuEsvaziar() {
        ClinicaDeTeste c = cenario.novaClinica();
        var termo = mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + "/termos").header("Authorization",
                "Bearer " + c.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content("{\"modeloId\":\""
                        + c.modeloTermoId() + "\",\"nomeAssinante\":\"Paciente Fictício\",\"aceite\":true}")
                .exchange();
        assertThat(termo).hasStatus(201);
        var aplicacao = mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + "/produtos-aplicados").header(
                "Authorization", "Bearer " + c.token(DERMATOLOGISTA)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"produtoId\":\"" + c.produtoId()
                        + "\",\"lote\":\"L1\",\"validade\":\"2035-12-31\",\"quantidade\":1}")
                .exchange();
        assertThat(aplicacao).hasStatus(201);

        for (String tabela : new String[]{"termo_assinado", "aplicacao_produto"}) {
            assertThatThrownBy(() -> jdbc.update("UPDATE " + tabela + " SET criado_em = now()")).isInstanceOf(
                    DataAccessException.class).hasMessageContaining("imutável");
            assertThatThrownBy(() -> jdbc.update("DELETE FROM " + tabela)).isInstanceOf(DataAccessException.class)
                    .hasMessageContaining("imutável");
            assertThatThrownBy(() -> jdbc.execute("TRUNCATE " + tabela)).isInstanceOf(DataAccessException.class)
                    .hasMessageContaining("imutável");
        }
    }
}
