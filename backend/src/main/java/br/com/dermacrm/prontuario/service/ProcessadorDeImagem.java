package br.com.dermacrm.prontuario.service;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.ExifIFD0Directory;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Set;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Prepara a foto clínica antes de ela chegar ao bucket: só JPEG ou PNG, tamanho em pixels limitado
 * (contra bomba de descompressão), orientação aplicada e imagem recodificada do zero. A recodificação
 * descarta todo metadado (EXIF, GPS, modelo do aparelho, miniatura embutida), então nada disso é gravado.
 */
final class ProcessadorDeImagem {

    static final long MAXIMO_DE_PIXELS = 25_000_000L;
    /** No máximo duas fotos decodificadas ao mesmo tempo: cada uma ocupa até uns 300 MB de memória. */
    private static final java.util.concurrent.Semaphore VAGAS = new java.util.concurrent.Semaphore(2, true);
    static final int LADO_DA_MINIATURA = 480;
    private static final Set<String> FORMATOS = Set.of("jpeg", "png");

    record Processada(byte[] jpeg, byte[] miniatura, int largura, int altura) {
    }

    static final class ImagemInvalida extends RuntimeException {
        ImagemInvalida(String mensagem) {
            super(mensagem);
        }
    }

    private ProcessadorDeImagem() {
    }

    static Processada processar(byte[] original) {
        conferirCabecalho(original);
        try {
            if (!VAGAS.tryAcquire(20, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new ImagemInvalida("Muitas fotos sendo processadas agora. Tente de novo em instantes.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ImagemInvalida("Envio interrompido. Tente de novo.");
        }
        try {
            return decodificar(original);
        } finally {
            VAGAS.release();
        }
    }

    private static Processada decodificar(byte[] original) {
        BufferedImage lida;
        try {
            lida = ImageIO.read(new ByteArrayInputStream(original));
        } catch (IOException | RuntimeException e) {
            throw new ImagemInvalida("Não foi possível ler a imagem. Envie uma foto JPEG ou PNG.");
        }
        if (lida == null) {
            throw new ImagemInvalida("Não foi possível ler a imagem. Envie uma foto JPEG ou PNG.");
        }
        BufferedImage imagem = orientar(rgb(lida), orientacao(original));
        BufferedImage mini = reduzir(imagem, LADO_DA_MINIATURA);
        return new Processada(jpeg(imagem, 0.9f), jpeg(mini, 0.85f), imagem.getWidth(), imagem.getHeight());
    }

    /** Lê formato e dimensões sem decodificar os pixels. */
    private static void conferirCabecalho(byte[] original) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(original))) {
            var leitores = ImageIO.getImageReaders(in);
            if (in == null || !leitores.hasNext()) {
                throw new ImagemInvalida("Formato não aceito. Envie uma foto JPEG ou PNG.");
            }
            ImageReader leitor = leitores.next();
            try {
                if (!FORMATOS.contains(leitor.getFormatName().toLowerCase())) {
                    throw new ImagemInvalida("Formato não aceito. Envie uma foto JPEG ou PNG.");
                }
                leitor.setInput(in, true, true);
                long pixels = (long) leitor.getWidth(0) * leitor.getHeight(0);
                if (pixels <= 0 || pixels > MAXIMO_DE_PIXELS) {
                    throw new ImagemInvalida("A imagem tem pixels demais. O limite é 25 megapixels.");
                }
            } finally {
                leitor.dispose();
            }
        } catch (IOException e) {
            throw new ImagemInvalida("Não foi possível ler a imagem. Envie uma foto JPEG ou PNG.");
        }
    }

    /** Orientação gravada pela câmera (1 a 8); 1 quando não há EXIF. Só é lida, nunca copiada. */
    static int orientacao(byte[] original) {
        try {
            var dir = ImageMetadataReader.readMetadata(new ByteArrayInputStream(original)).getFirstDirectoryOfType(
                    ExifIFD0Directory.class);
            if (dir != null && dir.containsTag(ExifIFD0Directory.TAG_ORIENTATION)) {
                return dir.getInt(ExifIFD0Directory.TAG_ORIENTATION);
            }
        } catch (Exception e) {
            // Sem EXIF legível: a imagem fica como veio.
        }
        return 1;
    }

    private static BufferedImage rgb(BufferedImage img) {
        if (img.getType() == BufferedImage.TYPE_INT_RGB) {
            return img;
        }
        BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return rgb;
    }

    static BufferedImage orientar(BufferedImage img, int orientacao) {
        if (orientacao <= 1 || orientacao > 8) {
            return img;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        boolean gira = orientacao >= 5;
        AffineTransform t = new AffineTransform();
        switch (orientacao) {
            case 2 -> {
                t.translate(w, 0);
                t.scale(-1, 1);
            }
            case 3 -> {
                t.translate(w, h);
                t.rotate(Math.PI);
            }
            case 4 -> {
                t.translate(0, h);
                t.scale(1, -1);
            }
            case 5 -> {
                t.rotate(-Math.PI / 2);
                t.scale(-1, 1);
            }
            case 6 -> {
                t.translate(h, 0);
                t.rotate(Math.PI / 2);
            }
            case 7 -> {
                t.scale(-1, 1);
                t.translate(-h, 0);
                t.translate(0, w);
                t.rotate(3 * Math.PI / 2);
            }
            default -> {
                t.translate(0, w);
                t.rotate(3 * Math.PI / 2);
            }
        }
        BufferedImage saida = new BufferedImage(gira ? h : w, gira ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = saida.createGraphics();
        g.drawImage(img, t, null);
        g.dispose();
        return saida;
    }

    private static BufferedImage reduzir(BufferedImage img, int lado) {
        double escala = Math.min(1.0, (double) lado / Math.max(img.getWidth(), img.getHeight()));
        int w = Math.max(1, (int) Math.round(img.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(img.getHeight() * escala));
        BufferedImage mini = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = mini.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();
        return mini;
    }

    /** Codifica sem passar metadados ao escritor: a saída só tem o cabeçalho JFIF. */
    private static byte[] jpeg(BufferedImage img, float qualidade) {
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
        var saida = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(saida)) {
            escritor.setOutput(out);
            ImageWriteParam param = escritor.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(qualidade);
            escritor.write(null, new IIOImage(img, null, null), param);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao codificar a imagem", e);
        } finally {
            escritor.dispose();
        }
        return saida.toByteArray();
    }
}
