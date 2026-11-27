package br.com.dermacrm.administracao;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.EmailCapturado;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.administracao.domain.Totp;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Seção 6.1 do documento, ponta a ponta pela API. */
@TesteDeIntegracao
class AutenticacaoIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    ClinicaDeTeste c;
    String ip;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
        ip = "10.0." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);
    }

    @Test
    void recepcaoEntraDiretoERecebeTokenECookieSeguro() {
        var r = login(c.usuario(RECEPCAO).email(), Cenario.SENHA);
        assertThat(r).hasStatusOk();
        assertThat(r).bodyJson().extractingPath("$.etapa").isEqualTo("CONCLUIDO");
        assertThat(r).bodyJson().extractingPath("$.tokenAcesso").isNotNull();
        assertThat(r).bodyJson().extractingPath("$.usuario.permissoes").asArray().contains("AGENDA_EDITAR")
                .doesNotContain("PRONTUARIO_LER");
        String setCookie = r.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("dermacrm_refresh=").contains("HttpOnly").contains("Secure").contains(
                "SameSite=Strict").contains("Path=/api/v1/auth");
        assertThat(corpo(r)).doesNotContain(cookieDe(r).getValue());
    }

    @Test
    void senhaErradaEEmailInexistenteTemAMesmaResposta() {
        var errada = login(c.usuario(RECEPCAO).email(), "SenhaErrada999");
        var inexistente = login("ninguem-" + UUID.randomUUID() + "@teste.local", "SenhaErrada999");
        assertThat(errada).hasStatus(401).bodyJson().extractingPath("$.codigo").isEqualTo("credenciais-invalidas");
        assertThat(inexistente).hasStatus(401).bodyJson().extractingPath("$.detail").isEqualTo(
                "Email ou senha inválidos.");
    }

    @Test
    void cincoFalhasBloqueiamAContaSemRevelarQueOEmailExiste() {
        String email = c.usuario(FINANCEIRO).email();
        for (int i = 0; i < 5; i++) {
            assertThat(login(email, "SenhaErrada999")).hasStatus(401);
        }
        var bloqueada = login(email, Cenario.SENHA);
        assertThat(bloqueada).as("mesma resposta de senha errada").hasStatus(401).bodyJson().extractingPath(
                "$.codigo").isEqualTo("credenciais-invalidas");
        assertThat(EmailCapturado.ultimoPara(email).assunto()).contains("bloqueado");
    }

    @Test
    void bearerVencidoNaoImpedeRenovarNemSair() {
        var r = login(c.usuario(RECEPCAO).email(), Cenario.SENHA);
        Cookie cookie = cookieDe(r);
        var renovado = mvc.post().uri("/api/v1/auth/refresh").header("Authorization", "Bearer token.vencido.x")
                .cookie(cookie).exchange();
        assertThat(renovado).hasStatusOk();
        Cookie novo = cookieDe(renovado);
        assertThat(mvc.post().uri("/api/v1/auth/logout").header("Authorization", "Bearer lixo").cookie(novo))
                .hasStatus(204);
        assertThat(refresh(novo)).as("logout revogou o refresh mesmo com Bearer inválido").hasStatus(401);
    }

    @Test
    void doisRefreshSimultaneosComOMesmoCookieGeramUmaSessaoSo() throws Exception {
        Cookie cookie = cookieDe(login(c.usuario(ENFERMAGEM).email(), Cenario.SENHA));
        var pronto = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.Callable<Integer> tarefa = () -> {
            pronto.await();
            return refresh(cookie).getResponse().getStatus();
        };
        var a = pool.submit(tarefa);
        var b = pool.submit(tarefa);
        pronto.countDown();
        java.util.List<Integer> status = java.util.List.of(a.get(), b.get());
        pool.shutdown();
        assertThat(status).containsExactlyInAnyOrder(200, 401);
    }

    @Test
    void usuarioRebaixadoPerdeOTokenNaHora() {
        String token = JsonPath.read(corpo(login(c.usuario(FINANCEIRO).email(), Cenario.SENHA)), "$.tokenAcesso");
        assertThat(eu(token)).hasStatusOk();
        var r = mvc.put().uri("/api/v1/usuarios/" + c.usuario(FINANCEIRO).id()).header("Authorization", "Bearer "
                + c.token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Rebaixado\","
                        + "\"email\":\"" + c.usuario(FINANCEIRO).email() + "\",\"perfis\":[\"RECEPCAO\"]}")
                .exchange();
        assertThat(r).hasStatusOk();
        assertThat(eu(token)).as("token emitido antes da troca de perfil").hasStatus(401);
    }

    @Test
    void metricasDoActuatorNaoFicamExpostasNaApi() {
        assertThat(mvc.get().uri("/actuator/prometheus").header("Authorization", "Bearer " + c.token(ADMINISTRADOR)))
                .hasStatus(403);
        assertThat(mvc.get().uri("/actuator/health/liveness")).hasStatusOk();
    }

    @Test
    void medicoPrecisaDoSegundoFatorAntesDeReceberToken() {
        var passo1 = login(c.usuario(DERMATOLOGISTA).email(), Cenario.SENHA);
        assertThat(passo1).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("TOTP");
        assertThat(passo1).bodyJson().extractingPath("$.tokenAcesso").isNull();
        assertThat(passo1.getResponse().getHeader("Set-Cookie")).isNull();
        String desafio = JsonPath.read(corpo(passo1), "$.desafio");

        assertThat(totp(desafio, "000000")).hasStatus(401).bodyJson().extractingPath("$.codigo").isEqualTo(
                "codigo-invalido");
        String codigo = Totp.gerarAgora(Cenario.SEGREDO_TOTP, Instant.now());
        var passo2 = totp(desafio, codigo);
        assertThat(passo2).hasStatusOk().bodyJson().extractingPath("$.tokenAcesso").isNotNull();
        assertThat(totp(desafio, codigo)).as("desafio e código não servem duas vezes").hasStatus(401);
    }

    @Test
    void administradorSemTotpConfiguraNoPrimeiroLogin() {
        String admin = c.usuario(ADMINISTRADOR).email();
        var redefinir = mvc.post().uri("/api/v1/usuarios/" + c.usuario(ADMINISTRADOR).id() + "/totp/redefinir")
                .header("Authorization", "Bearer " + c.token(ADMINISTRADOR)).exchange();
        assertThat(redefinir).hasStatus(204);

        var passo1 = login(admin, Cenario.SENHA);
        assertThat(passo1).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("CONFIGURAR_TOTP");
        String segredo = JsonPath.read(corpo(passo1), "$.segredoTotp");
        String uri = JsonPath.read(corpo(passo1), "$.otpauthUri");
        assertThat(uri).startsWith("otpauth://totp/").contains(segredo);
        var passo2 = totp(JsonPath.read(corpo(passo1), "$.desafio"), Totp.gerarAgora(segredo, Instant.now()));
        assertThat(passo2).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("CONCLUIDO");
    }

    @Test
    void refreshGiraEReusoDerrubaAFamilia() {
        Cookie primeiro = cookieDe(login(c.usuario(ENFERMAGEM).email(), Cenario.SENHA));
        var renovado = refresh(primeiro);
        assertThat(renovado).hasStatusOk().bodyJson().extractingPath("$.tokenAcesso").isNotNull();
        Cookie segundo = cookieDe(renovado);
        assertThat(segundo.getValue()).isNotEqualTo(primeiro.getValue());

        assertThat(refresh(primeiro)).as("reuso do refresh antigo").hasStatus(401);
        assertThat(refresh(segundo)).as("a família inteira foi revogada").hasStatus(401);
    }

    @Test
    void logoutRevogaTokenDeAcessoERefresh() {
        var r = login(c.usuario(RECEPCAO).email(), Cenario.SENHA);
        String token = JsonPath.read(corpo(r), "$.tokenAcesso");
        Cookie cookie = cookieDe(r);
        assertThat(eu(token)).hasStatusOk();

        var saida = mvc.post().uri("/api/v1/auth/logout").header("Authorization", "Bearer " + token).cookie(cookie)
                .exchange();
        assertThat(saida).hasStatus(204);
        assertThat(saida.getResponse().getHeader("Set-Cookie")).contains("Max-Age=0");
        assertThat(eu(token)).as("token de acesso revogado no Redis").hasStatus(401);
        assertThat(refresh(cookie)).hasStatus(401);
    }

    @Test
    void refreshSemCookieDevolve401() {
        assertThat(mvc.post().uri("/api/v1/auth/refresh")).hasStatus(401);
    }

    @Test
    void recuperacaoDeSenhaPorEmailComLinkDeUsoUnico() {
        String email = c.usuario(RECEPCAO).email();
        assertThat(post("/api/v1/auth/senha/esqueci", "{\"email\":\"" + email + "\"}")).hasStatus(202);
        assertThat(post("/api/v1/auth/senha/esqueci", "{\"email\":\"nao-existe@teste.local\"}")).hasStatus(202);

        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(EmailCapturado.ultimoPara(email).texto());
        assertThat(m.find()).isTrue();
        String token = m.group(1);
        String corpo = "{\"token\":\"" + token + "\",\"novaSenha\":\"NovaSenhaForte2026\"}";
        assertThat(post("/api/v1/auth/senha/redefinir", "{\"token\":\"" + token + "\",\"novaSenha\":\"fraca\"}"))
                .hasStatus(400);
        assertThat(post("/api/v1/auth/senha/redefinir", corpo)).hasStatus(204);
        assertThat(post("/api/v1/auth/senha/redefinir", corpo)).as("link de uso único").hasStatus(422);
        assertThat(login(email, Cenario.SENHA)).hasStatus(401);
        assertThat(login(email, "NovaSenhaForte2026")).hasStatusOk();
    }

    @Test
    void novoUsuarioRecebeConviteEDefineASenha() {
        String email = "convidado-" + UUID.randomUUID().toString().substring(0, 8) + "@teste.dermacrm.local";
        var criado = mvc.post().uri("/api/v1/usuarios").header("Authorization", "Bearer " + c.token(ADMINISTRADOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Convidado\",\"email\":\"" + email
                        + "\",\"perfis\":[\"RECEPCAO\"]}")
                .exchange();
        assertThat(criado).hasStatus(201).bodyJson().extractingPath("$.senhaDefinida").isEqualTo(false);
        assertThat(login(email, Cenario.SENHA)).as("sem senha ainda").hasStatus(401);
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(EmailCapturado.ultimoPara(email).texto());
        assertThat(m.find()).isTrue();
        assertThat(post("/api/v1/auth/senha/redefinir", "{\"token\":\"" + m.group(1)
                + "\",\"novaSenha\":\"SenhaDoConvite2026\"}")).hasStatus(204);
        assertThat(login(email, "SenhaDoConvite2026")).hasStatusOk();
    }

    @Test
    void emailDuplicadoMesmoEmOutraClinicaDevolve409() {
        ClinicaDeTeste outra = cenario.novaClinica();
        var r = mvc.post().uri("/api/v1/usuarios").header("Authorization", "Bearer " + c.token(ADMINISTRADOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Cópia\",\"email\":\"" + outra.usuario(
                        RECEPCAO).email() + "\",\"perfis\":[\"RECEPCAO\"]}")
                .exchange();
        assertThat(r).hasStatus(409).bodyJson().extractingPath("$.codigo").isEqualTo("email-em-uso");
    }

    @Test
    void administradorNaoTiraOProprioAcesso() {
        var r = mvc.put().uri("/api/v1/usuarios/" + c.usuario(ADMINISTRADOR).id()).header("Authorization", "Bearer "
                + c.token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Eu\",\"email\":\""
                        + c.usuario(ADMINISTRADOR).email() + "\",\"perfis\":[\"RECEPCAO\"]}")
                .exchange();
        assertThat(r).hasStatus(422).bodyJson().extractingPath("$.codigo").isEqualTo("auto-bloqueio");
    }

    @Test
    void limiteDeTentativasDeLoginDevolve429() {
        int ultimo = 0;
        for (int i = 0; i < 12; i++) {
            ultimo = login("limite-" + i + "@teste.local", "QualquerSenha1").getResponse().getStatus();
        }
        assertThat(ultimo).isEqualTo(429);
    }

    private MvcTestResult login(String email, String senha) {
        return post("/api/v1/auth/login", "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}");
    }

    private MvcTestResult totp(String desafio, String codigo) {
        return post("/api/v1/auth/totp", "{\"desafio\":\"" + desafio + "\",\"codigo\":\"" + codigo + "\"}");
    }

    private MvcTestResult refresh(Cookie cookie) {
        return mvc.post().uri("/api/v1/auth/refresh").cookie(cookie).with(r -> {
            r.setRemoteAddr(ip);
            return r;
        }).exchange();
    }

    private MvcTestResult eu(String token) {
        return mvc.get().uri("/api/v1/auth/eu").header("Authorization", "Bearer " + token).exchange();
    }

    private MvcTestResult post(String uri, String json) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json).with(r -> {
            r.setRemoteAddr(ip);
            return r;
        }).exchange();
    }

    private static Cookie cookieDe(MvcTestResult r) {
        String header = r.getResponse().getHeader("Set-Cookie");
        String valor = header.substring(header.indexOf('=') + 1, header.indexOf(';'));
        return new Cookie("dermacrm_refresh", valor);
    }

    private static String corpo(MvcTestResult r) {
        try {
            return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
