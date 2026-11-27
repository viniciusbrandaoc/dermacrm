package br.com.dermacrm.compartilhado.auditoria;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.hibernate.envers.AuditReaderFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** log_acesso e Envers prontos para os módulos clínicos das próximas fases. */
@TesteDeIntegracao
class AuditoriaIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    RegistroDeAcesso registro;

    @Autowired
    JwtDecoder decoder;

    @Autowired
    OperacaoDeSistema sistema;

    @Autowired
    EntityManager em;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acessoRegistradoApareceSoParaAClinicaDeQuemAcessou() throws Exception {
        ClinicaDeTeste a = cenario.novaClinica();
        ClinicaDeTeste b = cenario.novaClinica();
        UUID paciente = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(decoder.decode(a.token(
                DERMATOLOGISTA))));
        registro.registrar("prontuario", UUID.randomUUID(), paciente, AcaoDeAcesso.LEITURA);
        SecurityContextHolder.clearContext();

        var daClinicaA = mvc.get().uri("/api/v1/auditoria/acessos?pacienteId=" + paciente).header("Authorization",
                "Bearer " + a.token(ADMINISTRADOR)).exchange();
        assertThat(daClinicaA).hasStatusOk().bodyJson().extractingPath("$.total").isEqualTo(1);
        assertThat(daClinicaA).bodyJson().extractingPath("$.itens[0].usuarioId").isEqualTo(a.usuario(DERMATOLOGISTA)
                .id().toString());
        assertThat(daClinicaA).bodyJson().extractingPath("$.itens[0].acao").isEqualTo("LEITURA");

        var daClinicaB = mvc.get().uri("/api/v1/auditoria/acessos?pacienteId=" + paciente).header("Authorization",
                "Bearer " + b.token(ADMINISTRADOR)).exchange();
        assertThat(daClinicaB).hasStatusOk().bodyJson().extractingPath("$.total").isEqualTo(0);
    }

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    void logAcessoNaoPodeSerAlteradoNemApagadoNemPorSql() {
        ClinicaDeTeste c = cenario.novaClinica();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(decoder.decode(c.token(
                DERMATOLOGISTA))));
        registro.registrar("prontuario", UUID.randomUUID(), UUID.randomUUID(), AcaoDeAcesso.LEITURA);
        SecurityContextHolder.clearContext();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "update log_acesso set ip = 'x' where clinica_id = ?", c.id())).hasMessageContaining("imutável");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "delete from log_acesso where clinica_id = ?", c.id())).hasMessageContaining("imutável");
    }

    @Test
    void alteracaoDeUsuarioGeraRevisaoComQuemAlterou() {
        ClinicaDeTeste c = cenario.novaClinica();
        UUID alvo = c.usuario(RECEPCAO).id();
        var r = mvc.put().uri("/api/v1/usuarios/" + alvo).header("Authorization", "Bearer " + c.token(ADMINISTRADOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Nome Alterado\",\"email\":\"" + c
                        .usuario(RECEPCAO).email() + "\",\"perfis\":[\"RECEPCAO\",\"FINANCEIRO\"]}")
                .exchange();
        assertThat(r).hasStatusOk();

        List<UUID> autores = sistema.comoSistema(() -> {
            var leitor = AuditReaderFactory.get(em);
            return leitor.getRevisions(Usuario.class, alvo).stream()
                    .map(n -> leitor.findRevision(Revisao.class, n).getUsuarioId())
                    .toList();
        });
        assertThat(autores).contains(c.usuario(ADMINISTRADOR).id());
    }
}
