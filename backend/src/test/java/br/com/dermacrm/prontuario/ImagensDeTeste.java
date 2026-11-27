package br.com.dermacrm.prontuario;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;

/** Imagens sintéticas para teste: JPEG com EXIF de orientação e de GPS, como sai de um celular. */
public final class ImagensDeTeste {

    private ImagensDeTeste() {
    }

    public static byte[] jpeg(int largura, int altura) {
        return codificar(largura, altura, "jpeg");
    }

    public static byte[] png(int largura, int altura) {
        return codificar(largura, altura, "png");
    }

    private static byte[] codificar(int largura, int altura, String formato) {
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(new Color(224, 186, 160));
        g.fillRect(0, 0, largura, altura);
        g.setColor(new Color(110, 70, 50));
        g.fillOval(largura / 4, altura / 4, largura / 2, altura / 2);
        g.dispose();
        var saida = new ByteArrayOutputStream();
        try {
            ImageIO.write(img, formato, saida);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return saida.toByteArray();
    }

    /** JPEG com um segmento APP1 Exif: orientação e GPS (latitude sul), logo depois do APP0. */
    public static byte[] jpegComExif(int largura, int altura, int orientacao) {
        byte[] base = jpeg(largura, altura);
        ByteBuffer tiff = ByteBuffer.allocate(56);
        tiff.put(new byte[]{'M', 'M', 0, 42, 0, 0, 0, 8});
        tiff.putShort((short) 2);
        tiff.putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) orientacao).putShort((short) 0);
        tiff.putShort((short) 0x8825).putShort((short) 4).putInt(1).putInt(38);
        tiff.putInt(0);
        tiff.putShort((short) 1);
        tiff.putShort((short) 0x0001).putShort((short) 2).putInt(2).put(new byte[]{'S', 0, 0, 0});
        tiff.putInt(0);
        byte[] exif = tiff.array();
        int tamanhoApp1 = 2 + 6 + exif.length;
        int fimApp0 = 4 + (((base[4] & 0xff) << 8) | (base[5] & 0xff));
        var saida = new ByteArrayOutputStream();
        saida.write(base, 0, fimApp0);
        saida.write(0xFF);
        saida.write(0xE1);
        saida.write(tamanhoApp1 >> 8);
        saida.write(tamanhoApp1 & 0xff);
        saida.writeBytes(new byte[]{'E', 'x', 'i', 'f', 0, 0});
        saida.writeBytes(exif);
        saida.write(base, fimApp0, base.length - fimApp0);
        return saida.toByteArray();
    }
}
