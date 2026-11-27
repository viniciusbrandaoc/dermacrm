package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import br.com.dermacrm.prontuario.domain.Anamnese;
import br.com.dermacrm.prontuario.domain.CamposDaAnamnese;
import br.com.dermacrm.prontuario.domain.Evolucao;
import br.com.dermacrm.prontuario.domain.FotoClinica;
import br.com.dermacrm.prontuario.domain.Lesao;
import br.com.dermacrm.prontuario.domain.TipoFoto;
import br.com.dermacrm.prontuario.domain.Vista;
import br.com.dermacrm.prontuario.repository.AnamneseRepository;
import br.com.dermacrm.prontuario.repository.EvolucaoRepository;
import br.com.dermacrm.prontuario.repository.FotoClinicaRepository;
import br.com.dermacrm.prontuario.repository.LesaoRepository;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Random;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Prontuário fictício para a demo: anamnese, evoluções assinadas e lesões com fotos sintéticas
 * (desenhadas aqui, sem nenhuma imagem real) em três datas, para mostrar a comparação lado a lado.
 */
@Component
@Profile("demo")
@Order(40)
class SeedDemoProntuario implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoProntuario.class);
    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final OperacaoDeSistema sistema;
    private final PacientesApi pacientes;
    private final AdministracaoApi administracao;
    private final AnamneseRepository anamneses;
    private final EvolucaoRepository evolucoes;
    private final LesaoRepository lesoes;
    private final FotoClinicaRepository fotos;
    private final ArmazenamentoDeArquivos arquivos;
    private final JsonMapper json;

    SeedDemoProntuario(OperacaoDeSistema sistema, PacientesApi pacientes, AdministracaoApi administracao,
            AnamneseRepository anamneses, EvolucaoRepository evolucoes, LesaoRepository lesoes,
            FotoClinicaRepository fotos, ArmazenamentoDeArquivos arquivos, JsonMapper json) {
        this.sistema = sistema;
        this.pacientes = pacientes;
        this.administracao = administracao;
        this.anamneses = anamneses;
        this.evolucoes = evolucoes;
        this.lesoes = lesoes;
        this.fotos = fotos;
        this.arquivos = arquivos;
        this.json = json;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            sistema.comoClinica(CLINICA_DEMO, () -> {
                semear();
                return null;
            });
        } catch (RuntimeException e) {
            // Sem S3 de pé a demo sobe do mesmo jeito; só fica sem as fotos de exemplo.
            log.warn("Seed do prontuário não concluído ({})", e.getClass().getSimpleName());
        }
    }

    private void semear() {
        if (lesoes.count() > 0) {
            return;
        }
        var dermato = administracao.profissionais().stream().filter(p -> "Dermatologia".equals(p.especialidade()))
                .findFirst();
        var lista = pacientes.ativos(3);
        if (dermato.isEmpty() || lista.isEmpty()) {
            return;
        }
        UUID medica = dermato.get().id();
        LocalDate hoje = LocalDate.now(ProntuarioService.FUSO);
        int n = 0;
        for (var p : lista) {
            UUID pid = p.id();
            var anamnese = new Anamnese(pid, json.writeValueAsString(new CamposDaAnamnese(
                    "Pinta nas costas que parece estar crescendo.", "Alta: praia nos fins de semana", n % 2 == 0,
                    true, false, "Anticoncepcional oral", "Nenhuma", "Nenhuma", "Nenhum", "Não fuma",
                    "Pais com histórico de carcinoma basocelular.")));
            anamnese.paraClinica(CLINICA_DEMO);
            anamneses.save(anamnese);

            Evolucao primeira = new Evolucao(pid, null, medica, new Evolucao.Conteudo(
                    "Pinta no dorso notada pelo cônjuge.",
                    "Lesão pigmentada de 4 mm no dorso, bordas regulares, duas cores à dermatoscopia.", "D22.5",
                    "Nevo melanocítico do tronco", "Acompanhamento com foto e dermatoscopia em 3 meses.",
                    "Protetor solar FPS 50, reaplicar a cada 2 horas."));
            primeira.paraClinica(CLINICA_DEMO);
            primeira.assinar(medica);
            evolucoes.save(primeira);
            Evolucao segunda = new Evolucao(pid, null, medica, new Evolucao.Conteudo(
                    "Retorno do acompanhamento.", "Lesão do dorso com 6 mm e borda irregular em um quadrante.",
                    "D48.5", "Neoplasia de comportamento incerto da pele",
                    "Biópsia excisional agendada; pedido de anatomopatológico.", null));
            segunda.paraClinica(CLINICA_DEMO);
            segunda.assinar(medica);
            evolucoes.save(segunda);

            Lesao dorso = lesao(pid, Vista.COSTAS, 40, 34, "Dorso", "Nevo em acompanhamento");
            Lesao face = lesao(pid, Vista.FRENTE, 46, 9, "Face", "Melasma malar");
            int[] meses = {6, 3, 0};
            for (int i = 0; i < meses.length; i++) {
                LocalDate data = hoje.minusMonths(meses[i]);
                foto(medica, dorso, TipoFoto.CLINICA, data, desenhar(60 + i * 22, i, false, 11L + n));
                foto(medica, dorso, TipoFoto.DERMATOSCOPICA, data, desenhar(150 + i * 40, i, true, 23L + n));
            }
            foto(medica, face, TipoFoto.CLINICA, hoje.minusMonths(2), desenhar(120, 0, false, 37L + n));
            n++;
        }
        log.info("Seed de demonstração: prontuário de {} pacientes com fotos sintéticas", n);
    }

    private Lesao lesao(UUID pacienteId, Vista vista, int x, int y, String regiao, String descricao) {
        Lesao l = new Lesao(pacienteId, vista, BigDecimal.valueOf(x), BigDecimal.valueOf(y), regiao, descricao);
        l.paraClinica(CLINICA_DEMO);
        return lesoes.save(l);
    }

    private void foto(UUID autor, Lesao l, TipoFoto tipo, LocalDate data, byte[] imagem) {
        var p = ProcessadorDeImagem.processar(imagem);
        UUID id = UUID.randomUUID();
        String base = "clinicas/" + CLINICA_DEMO + "/pacientes/" + l.getPacienteId() + "/fotos/" + id;
        arquivos.guardar(base + ".jpg", p.jpeg(), "image/jpeg");
        arquivos.guardar(base + "-miniatura.jpg", p.miniatura(), "image/jpeg");
        var f = new FotoClinica(id, l.getPacienteId(), l.getId(), tipo, base + ".jpg", base + "-miniatura.jpg", p
                .largura(), p.altura(), p.jpeg().length, data, "Foto sintética de demonstração",
                autor);
        f.paraClinica(CLINICA_DEMO);
        fotos.save(f);
    }

    /** Pele com uma lesão pigmentada que cresce e fica mais irregular a cada etapa. */
    static byte[] desenhar(int raio, int etapa, boolean dermatoscopia, long semente) {
        int w = 960;
        int h = 720;
        var rnd = new Random(semente);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, w * 0.7f, new float[]{0f, 1f}, new Color[]{
                new Color(236, 198, 172), new Color(214, 170, 142)}));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(200, 150, 125, 90));
        for (int i = 0; i < 900; i++) {
            g.fill(new Ellipse2D.Double(rnd.nextDouble() * w, rnd.nextDouble() * h, 2.5, 2.5));
        }
        Path2D.Double borda = new Path2D.Double();
        int pontos = 48;
        for (int i = 0; i <= pontos; i++) {
            double a = 2 * Math.PI * i / pontos;
            double irregular = 1 + (0.04 + etapa * 0.06) * Math.sin(a * 5 + semente) + rnd.nextDouble() * 0.05
                    * etapa;
            double x = w / 2.0 + Math.cos(a) * raio * 1.15 * irregular;
            double y = h / 2.0 + Math.sin(a) * raio * irregular;
            if (i == 0) {
                borda.moveTo(x, y);
            } else {
                borda.lineTo(x, y);
            }
        }
        g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, raio * 1.2f, new float[]{0f, 0.6f, 1f}, new Color[]{
                new Color(70, 40, 30), new Color(110, 70, 50), new Color(150, 100, 75)}));
        g.fill(borda);
        if (etapa > 0) {
            g.setColor(new Color(40, 25, 20, 160));
            g.fill(new Ellipse2D.Double(w / 2.0 + raio * 0.2, h / 2.0 - raio * 0.3, raio * 0.35, raio * 0.3));
        }
        if (dermatoscopia) {
            g.setColor(new Color(60, 40, 30, 120));
            g.setStroke(new BasicStroke(1.5f));
            for (int i = 0; i < 30; i++) {
                double y = h / 2.0 - raio + i * (2.0 * raio / 30);
                g.drawLine((int) (w / 2.0 - raio), (int) y, (int) (w / 2.0 + raio), (int) (y + rnd.nextInt(6)));
            }
            BufferedImage moldura = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D m = moldura.createGraphics();
            m.setColor(Color.BLACK);
            m.fillRect(0, 0, w, h);
            m.setComposite(java.awt.AlphaComposite.Clear);
            m.fill(new Ellipse2D.Double(w / 2.0 - 340, h / 2.0 - 340, 680, 680));
            m.dispose();
            g.drawImage(moldura, 0, 0, null);
        }
        g.dispose();
        var saida = new ByteArrayOutputStream();
        try {
            ImageIO.write(img, "jpeg", saida);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return saida.toByteArray();
    }
}
