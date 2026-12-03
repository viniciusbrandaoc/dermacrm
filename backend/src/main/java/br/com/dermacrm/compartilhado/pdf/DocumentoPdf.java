package br.com.dermacrm.compartilhado.pdf;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * Montador mínimo de PDF A4 com OpenPDF: cabeçalho da clínica, título, parágrafos, campos e tabela.
 * Só layout, sem dado de domínio: quem usa decide o que escrever. Não grava nada em disco.
 */
public final class DocumentoPdf {

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font NEGRITO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 11);

    private final ByteArrayOutputStream saida = new ByteArrayOutputStream();
    private final Document doc = new Document(PageSize.A4, 56, 56, 56, 56);

    private DocumentoPdf(String clinica, String titulo) {
        try {
            PdfWriter.getInstance(doc, saida);
            doc.open();
            adicionar(centralizado(clinica, TITULO));
            adicionar(new Paragraph(" "));
            adicionar(centralizado(titulo, NEGRITO));
            adicionar(new Paragraph(" "));
        } catch (DocumentException e) {
            throw new IllegalStateException("Não foi possível montar o PDF", e);
        }
    }

    public static DocumentoPdf novo(String clinica, String titulo) {
        return new DocumentoPdf(clinica, titulo);
    }

    public DocumentoPdf paragrafo(String texto) {
        adicionar(new Paragraph(texto, TEXTO));
        return this;
    }

    /** Linha "Rótulo: valor" com o rótulo em negrito. */
    public DocumentoPdf campo(String rotulo, String valor) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(rotulo + ": ", NEGRITO));
        p.add(new Chunk(valor, TEXTO));
        adicionar(p);
        return this;
    }

    public DocumentoPdf espaco() {
        adicionar(new Paragraph(" "));
        return this;
    }

    /** Tabela com cabeçalho em negrito; {@code largurasRelativas} tem um valor por coluna. */
    public DocumentoPdf tabela(List<String> cabecalho, List<List<String>> linhas, float[] largurasRelativas) {
        PdfPTable t = new PdfPTable(cabecalho.size());
        t.setWidthPercentage(100);
        try {
            t.setWidths(largurasRelativas);
        } catch (DocumentException e) {
            throw new IllegalArgumentException("Larguras incompatíveis com as colunas", e);
        }
        cabecalho.forEach(c -> t.addCell(new PdfPCell(new Phrase(c, NEGRITO))));
        linhas.forEach(l -> l.forEach(c -> t.addCell(new PdfPCell(new Phrase(c, TEXTO)))));
        adicionar(t);
        return this;
    }

    public byte[] gerar() {
        doc.close();
        return saida.toByteArray();
    }

    private void adicionar(Element e) {
        try {
            doc.add(e);
        } catch (DocumentException ex) {
            throw new IllegalStateException("Não foi possível montar o PDF", ex);
        }
    }

    private static Paragraph centralizado(String texto, Font fonte) {
        Paragraph p = new Paragraph(texto, fonte);
        p.setAlignment(Element.ALIGN_CENTER);
        return p;
    }
}
