package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.administracao.AdministracaoApi.CabecalhoDeDocumento;
import br.com.dermacrm.prontuario.domain.Atestado;
import br.com.dermacrm.prontuario.domain.ItemDeReceita;
import br.com.dermacrm.prontuario.domain.Receita;
import br.com.dermacrm.prontuario.domain.UsoDoMedicamento;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Monta o PDF de receita e de atestado a partir do registro emitido. Não grava nada em disco. */
final class GeradorDePdf {

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font NEGRITO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 11);
    private static final Font PEQUENA = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private GeradorDePdf() {
    }

    static byte[] receita(Receita r, List<ItemDeReceita> itens, CabecalhoDeDocumento c, String paciente) {
        return montar(c, "Receituário", doc -> {
            doc.add(linha("Paciente: ", paciente));
            doc.add(new Paragraph(" "));
            int n = 1;
            for (ItemDeReceita i : itens) {
                String uso = i.uso() == UsoDoMedicamento.ORAL ? "Uso oral" : "Uso tópico";
                doc.add(new Paragraph(n++ + ". " + i.medicamento() + "  (" + i.quantidade() + ")", NEGRITO));
                doc.add(new Paragraph(uso + ": " + i.posologia(), TEXTO));
                doc.add(new Paragraph(" ", PEQUENA));
            }
            if (r.getObservacao() != null) {
                doc.add(linha("Observações: ", r.getObservacao()));
            }
        }, r.getEmitidaEm().atZone(ProntuarioService.FUSO).toLocalDate());
    }

    static byte[] atestado(Atestado a, CabecalhoDeDocumento c, String paciente) {
        return montar(c, "Atestado médico", doc -> {
            String dias = a.getDiasAfastamento() == 1 ? "1 (um) dia" : a.getDiasAfastamento() + " dias";
            Paragraph p = new Paragraph("Atesto, para os devidos fins, que " + paciente
                    + " esteve sob meus cuidados em " + DATA.format(a.getDataAtestado())
                    + (a.getDiasAfastamento() > 0
                            ? " e necessita de afastamento de suas atividades por " + dias + "."
                            : ", sem necessidade de afastamento."),
                    TEXTO);
            p.setLeading(18);
            doc.add(p);
            if (a.isCidAutorizado() && a.getCid() != null) {
                doc.add(new Paragraph(" "));
                doc.add(linha("CID-10 (informado com autorização do paciente): ", a.getCid()));
            }
            if (a.getObservacao() != null) {
                doc.add(new Paragraph(" "));
                doc.add(linha("Observações: ", a.getObservacao()));
            }
        }, a.getEmitidoEm().atZone(ProntuarioService.FUSO).toLocalDate());
    }

    private interface Corpo {
        void escrever(Document doc) throws DocumentException;
    }

    private static byte[] montar(CabecalhoDeDocumento c, String titulo, Corpo corpo, LocalDate data) {
        var saida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 56, 56, 56, 56);
        try {
            PdfWriter.getInstance(doc, saida);
            doc.open();
            Paragraph clinica = new Paragraph(c.clinicaNome(), TITULO);
            clinica.setAlignment(Element.ALIGN_CENTER);
            doc.add(clinica);
            String contato = juntar(c.clinicaCnpj() == null ? null : "CNPJ " + c.clinicaCnpj(), c
                    .clinicaTelefone());
            if (!contato.isEmpty()) {
                Paragraph p = new Paragraph(contato, PEQUENA);
                p.setAlignment(Element.ALIGN_CENTER);
                doc.add(p);
            }
            doc.add(new Paragraph(" "));
            Paragraph t = new Paragraph(titulo, NEGRITO);
            t.setAlignment(Element.ALIGN_CENTER);
            doc.add(t);
            doc.add(new Paragraph(" "));
            corpo.escrever(doc);
            doc.add(new Paragraph("\n\n"));
            doc.add(new Paragraph(DATA.format(data), TEXTO));
            doc.add(new Paragraph("\n\n"));
            PdfPTable assinatura = new PdfPTable(1);
            assinatura.setWidthPercentage(55);
            assinatura.setHorizontalAlignment(Element.ALIGN_CENTER);
            PdfPCell cel = new PdfPCell(new Phrase(c.profissionalNome() + "\n" + crm(c), TEXTO));
            cel.setBorder(PdfPCell.TOP);
            cel.setHorizontalAlignment(Element.ALIGN_CENTER);
            assinatura.addCell(cel);
            doc.add(assinatura);
        } catch (DocumentException e) {
            throw new IllegalStateException("Não foi possível montar o PDF", e);
        } finally {
            doc.close();
        }
        return saida.toByteArray();
    }

    private static Paragraph linha(String rotulo, String valor) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(rotulo, NEGRITO));
        p.add(new Chunk(valor, TEXTO));
        return p;
    }

    private static String crm(CabecalhoDeDocumento c) {
        return c.crm() == null ? "CRM não informado" : "CRM " + c.crm() + (c.crmUf() == null ? "" : "/" + c.crmUf());
    }

    private static String juntar(String... partes) {
        var sb = new StringBuilder();
        for (String p : partes) {
            if (p != null && !p.isBlank()) {
                sb.append(sb.isEmpty() ? "" : "  |  ").append(p);
            }
        }
        return sb.toString();
    }
}
