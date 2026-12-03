package br.com.dermacrm.prontuario.controller;

import br.com.dermacrm.prontuario.controller.DocumentosDtos.*;
import br.com.dermacrm.prontuario.domain.ItemDeReceita;
import br.com.dermacrm.prontuario.service.DocumentosService;
import br.com.dermacrm.prontuario.service.DocumentosService.ArquivoPdf;
import br.com.dermacrm.prontuario.service.DocumentosService.AtestadoEmitido;
import br.com.dermacrm.prontuario.service.DocumentosService.LaudoGuardado;
import br.com.dermacrm.prontuario.service.DocumentosService.ReceitaEmitida;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Receita, atestado e laudo do paciente. Emitir e enviar: só dermatologia. Ler receita e atestado:
 * dermatologia. Laudos: dermatologia e enfermagem leem e baixam. Recepção, financeiro e administrador
 * recebem 403 em tudo.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Documentos do prontuário")
public class DocumentosController {

    static final String LER = "hasAuthority('PRONTUARIO_LER')";
    static final String EDITAR = "hasAuthority('PRONTUARIO_EDITAR')";
    static final String LER_LAUDO = "hasAnyAuthority('PRONTUARIO_LER', 'PRONTUARIO_LER_LIMITADO')";

    private final DocumentosService documentos;

    DocumentosController(DocumentosService documentos) {
        this.documentos = documentos;
    }

    @GetMapping("/pacientes/{pacienteId}/receitas")
    @PreAuthorize(LER)
    @Operation(summary = "Receitas emitidas para o paciente")
    public List<ReceitaDto> listarReceitas(@PathVariable UUID pacienteId) {
        return documentos.receitas(pacienteId).stream().map(DocumentosController::receita).toList();
    }

    @PostMapping("/pacientes/{pacienteId}/receitas")
    @PreAuthorize(EDITAR)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Emite uma receita (imutável depois de emitida)")
    public ReceitaDto emitirReceita(@PathVariable UUID pacienteId, @Valid @RequestBody EmitirReceitaRequest r) {
        var itens = r.itens().stream().map(i -> new ItemDeReceita(i.medicamento().strip(), i.posologia().strip(), i
                .quantidade().strip(), i.uso())).toList();
        return receita(documentos.emitirReceita(pacienteId, itens, r.observacao()));
    }

    @GetMapping(path = "/receitas/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize(LER)
    @Operation(summary = "Baixa a receita em PDF, gerada na hora")
    public ResponseEntity<byte[]> baixarReceita(@PathVariable UUID id) {
        return pdf(documentos.pdfDaReceita(id));
    }

    @GetMapping("/pacientes/{pacienteId}/atestados")
    @PreAuthorize(LER)
    @Operation(summary = "Atestados emitidos para o paciente")
    public List<AtestadoDto> listarAtestados(@PathVariable UUID pacienteId) {
        return documentos.atestados(pacienteId).stream().map(DocumentosController::atestado).toList();
    }

    @PostMapping("/pacientes/{pacienteId}/atestados")
    @PreAuthorize(EDITAR)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Emite um atestado; o CID só entra se o paciente autorizou")
    public AtestadoDto emitirAtestado(@PathVariable UUID pacienteId, @Valid @RequestBody EmitirAtestadoRequest r) {
        return atestado(documentos.emitirAtestado(pacienteId, r.diasAfastamento(), r.data(), r.cid(), r
                .cidAutorizado() != null && r.cidAutorizado(), r.observacao()));
    }

    @GetMapping(path = "/atestados/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize(LER)
    @Operation(summary = "Baixa o atestado em PDF, gerado na hora")
    public ResponseEntity<byte[]> baixarAtestado(@PathVariable UUID id) {
        return pdf(documentos.pdfDoAtestado(id));
    }

    @GetMapping("/pacientes/{pacienteId}/laudos")
    @PreAuthorize(LER_LAUDO)
    @Operation(summary = "Laudos em PDF do paciente")
    public List<LaudoDto> listarLaudos(@PathVariable UUID pacienteId) {
        return documentos.laudos(pacienteId).stream().map(DocumentosController::laudo).toList();
    }

    @PostMapping(path = "/pacientes/{pacienteId}/laudos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(EDITAR)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envia um laudo em PDF (até 10 MB, conferido pelo cabeçalho do arquivo)")
    public LaudoDto enviarLaudo(@PathVariable UUID pacienteId, @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam String titulo) throws IOException {
        return laudo(documentos.enviarLaudo(pacienteId, titulo, arquivo.getBytes()));
    }

    @GetMapping("/laudos/{id}/url")
    @PreAuthorize(LER_LAUDO)
    @Operation(summary = "URL assinada de 5 minutos para baixar o laudo")
    public UrlTemporariaDto urlDoLaudo(@PathVariable UUID id) {
        return new UrlTemporariaDto(documentos.urlDoLaudo(id));
    }

    private static ResponseEntity<byte[]> pdf(ArquivoPdf a) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(a.nome()).build()
                        .toString())
                .body(a.conteudo());
    }

    private static ReceitaDto receita(ReceitaEmitida e) {
        var r = e.receita();
        return new ReceitaDto(r.getId(), e.itens().stream().map(i -> new ItemDeReceitaDto(i.medicamento(), i
                .posologia(), i.quantidade(), i.uso())).toList(), r.getObservacao(), e.profissional(), r
                        .getEmitidaEm());
    }

    private static AtestadoDto atestado(AtestadoEmitido e) {
        var a = e.atestado();
        return new AtestadoDto(a.getId(), a.getDiasAfastamento(), a.getDataAtestado(), a.getCid(), a
                .isCidAutorizado(), a.getObservacao(), e.profissional(), a.getEmitidoEm());
    }

    private static LaudoDto laudo(LaudoGuardado g) {
        var l = g.laudo();
        return new LaudoDto(l.getId(), l.getTitulo(), l.getTamanhoBytes(), g.enviadoPor(), l.getCriadoEm());
    }
}
