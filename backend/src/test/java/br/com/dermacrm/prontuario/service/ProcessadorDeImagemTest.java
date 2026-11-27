package br.com.dermacrm.prontuario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.prontuario.ImagensDeTeste;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.GpsDirectory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ProcessadorDeImagemTest {

    @Test
    void removeExifEGpsEAplicaAOrientacao() throws Exception {
        byte[] doCelular = ImagensDeTeste.jpegComExif(40, 20, 6);
        assertThat(metadados(doCelular).getFirstDirectoryOfType(GpsDirectory.class)).as("a entrada tem GPS")
                .isNotNull();

        var p = ProcessadorDeImagem.processar(doCelular);

        Metadata saida = metadados(p.jpeg());
        assertThat(saida.getFirstDirectoryOfType(GpsDirectory.class)).isNull();
        assertThat(saida.getFirstDirectoryOfType(ExifIFD0Directory.class)).isNull();
        assertThat(metadados(p.miniatura()).getFirstDirectoryOfType(GpsDirectory.class)).isNull();
        assertThat(p.largura()).as("orientação 6 gira 90 graus").isEqualTo(20);
        assertThat(p.altura()).isEqualTo(40);
        assertThat(ImageIO.read(new ByteArrayInputStream(p.jpeg())).getWidth()).isEqualTo(20);
    }

    @Test
    void orientacoesComunsDoCelular() throws Exception {
        assertThat(ProcessadorDeImagem.processar(ImagensDeTeste.jpegComExif(40, 20, 8)).largura()).isEqualTo(20);
        assertThat(ProcessadorDeImagem.processar(ImagensDeTeste.jpegComExif(40, 20, 3)).largura()).isEqualTo(40);
        assertThat(ProcessadorDeImagem.processar(ImagensDeTeste.jpegComExif(40, 20, 5)).altura()).isEqualTo(40);
        assertThat(ProcessadorDeImagem.processar(ImagensDeTeste.jpegComExif(40, 20, 7)).altura()).isEqualTo(40);
        assertThat(ProcessadorDeImagem.processar(ImagensDeTeste.jpeg(40, 20)).largura()).isEqualTo(40);
    }

    @Test
    void pngViraJpegEMiniaturaTemNoMaximo480() throws Exception {
        var p = ProcessadorDeImagem.processar(ImagensDeTeste.png(1200, 600));
        assertThat(ImageIO.getImageReaders(ImageIO.createImageInputStream(new ByteArrayInputStream(p.jpeg())))
                .next().getFormatName()).isEqualToIgnoringCase("jpeg");
        var mini = ImageIO.read(new ByteArrayInputStream(p.miniatura()));
        assertThat(mini.getWidth()).isEqualTo(480);
        assertThat(mini.getHeight()).isEqualTo(240);
    }

    @Test
    void recusaOQueNaoEFotoJpegOuPng() {
        assertThatThrownBy(() -> ProcessadorDeImagem.processar("<svg onload=alert(1)>".getBytes(
                StandardCharsets.UTF_8))).isInstanceOf(ProcessadorDeImagem.ImagemInvalida.class);
        assertThatThrownBy(() -> ProcessadorDeImagem.processar(new byte[0])).isInstanceOf(
                ProcessadorDeImagem.ImagemInvalida.class);
        assertThatThrownBy(() -> ProcessadorDeImagem.processar(gif())).isInstanceOf(
                ProcessadorDeImagem.ImagemInvalida.class).hasMessageContaining("JPEG ou PNG");
    }

    @Test
    void recusaImagemComPixelsDemais() {
        byte[] png = ImagensDeTeste.png(10, 10);
        // Reescreve largura e altura no IHDR (bytes 16 a 23) para 20000 x 20000: 400 megapixels.
        byte[] gigante = png.clone();
        for (int i = 0; i < 2; i++) {
            int base = 16 + i * 4;
            gigante[base] = 0;
            gigante[base + 1] = 0;
            gigante[base + 2] = (byte) 0x4E;
            gigante[base + 3] = (byte) 0x20;
        }
        assertThatThrownBy(() -> ProcessadorDeImagem.processar(gigante)).isInstanceOf(
                ProcessadorDeImagem.ImagemInvalida.class);
    }

    private static byte[] gif() throws Exception {
        var img = new java.awt.image.BufferedImage(4, 4, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var out = new java.io.ByteArrayOutputStream();
        ImageIO.write(img, "gif", out);
        return out.toByteArray();
    }

    private static Metadata metadados(byte[] jpeg) throws Exception {
        return ImageMetadataReader.readMetadata(new ByteArrayInputStream(jpeg));
    }
}
