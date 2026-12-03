package br.com.dermacrm.lgpd;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.ADMINISTRADOR;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import br.com.dermacrm.prontuario.service.ArquivosOrfaosService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Arquivos órfãos: lista só o que não tem registro, nunca apaga sozinho e só remove com confirmação. */
@TesteDeIntegracao
class ArquivosOrfaosIT {

    @Autowired
    Cenario cenario;

    @Autowired
    ArmazenamentoDeArquivos arquivos;

    @Autowired
    ArquivosOrfaosService orfaos;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listaSoOrfaoDaPropriaClinicaEIgnoraObjetoRecente() {
        ClinicaDeTeste a = cenario.novaClinica();
        ClinicaDeTeste b = cenario.novaClinica();
        String chaveA = chave(a, "fotos");
        String chaveB = chave(b, "laudos");
        arquivos.guardar(chaveA, new byte[]{1}, "image/jpeg");
        arquivos.guardar(chaveB, new byte[]{1}, "application/pdf");

        Instant daquiADuasHoras = Instant.now().plus(2, ChronoUnit.HOURS);
        entrarComo(a);
        List<String> deA = orfaos.listar(daquiADuasHoras).stream().map(o -> o.chave()).toList();

        assertThat(deA).contains(chaveA).doesNotContain(chaveB);
        // Recém-enviado pode estar entre o arquivo e a linha do banco: fora da lista.
        assertThat(orfaos.listar().stream().map(o -> o.chave())).doesNotContain(chaveA);
    }

    @Test
    void removerExigeConfirmacaoESoApagaOQueContinuaOrfaoGravandoAuditoria() throws Exception {
        ClinicaDeTeste c = cenario.novaClinica();
        String chave = chave(c, "fotos");
        arquivos.guardar(chave, new byte[]{1}, "image/jpeg");
        String corpo = "{\"chaves\":[\"" + chave + "\"],\"confirmo\":false}";

        var semConfirmar = mvc.post().uri("/api/v1/lgpd/arquivos-orfaos/remocao").header("Authorization", "Bearer " + c
                .token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
        assertThat(semConfirmar).hasStatus(422);
        assertThat(arquivos.ler(chave)).hasSize(1);

        entrarComo(c);
        int removidos = orfaos.remover(List.of(chave, "clinicas/" + c.id() + "/pacientes/x/fotos/inexistente"), Instant
                .now().plus(2, ChronoUnit.HOURS));

        assertThat(removidos).isEqualTo(1);
        assertThat(orfaos.listar(Instant.now().plus(2, ChronoUnit.HOURS)).stream().map(o -> o.chave())).doesNotContain(
                chave);
        Integer auditoria = jdbc.queryForObject("select count(*) from log_acesso where clinica_id = ? and recurso like"
                + " 'arquivo-orfao:%' and acao = 'EXCLUSAO'", Integer.class, c.id());
        assertThat(auditoria).isEqualTo(1);
        String recurso = jdbc.queryForObject("select recurso from log_acesso where clinica_id = ? and recurso like"
                + " 'arquivo-orfao:%'", String.class, c.id());
        assertThat(recurso).hasSize("arquivo-orfao:".length() + 32).doesNotContain(chave);
    }

    @Test
    void conferenciaSemanalNaoApagaNada() {
        ClinicaDeTeste c = cenario.novaClinica();
        String chave = chave(c, "laudos");
        arquivos.guardar(chave, new byte[]{1}, "application/pdf");

        orfaos.conferirTodasAsClinicas();

        assertThat(arquivos.ler(chave)).hasSize(1);
    }

    private static String chave(ClinicaDeTeste c, String tipo) {
        return "clinicas/" + c.id() + "/pacientes/" + c.pacienteId() + "/" + tipo + "/" + UUID.randomUUID();
    }

    /** O serviço lê a clínica e o usuário do token; aqui monta o mesmo contexto que o filtro de segurança monta. */
    private void entrarComo(ClinicaDeTeste c) {
        Jwt jwt = Jwt.withTokenValue("teste").header("alg", "none").subject(c.usuario(ADMINISTRADOR).id().toString())
                .claim("clinica", c.id().toString()).claim("perfis", List.of("ADMINISTRADOR")).claim("email",
                        "admin@teste.local")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
