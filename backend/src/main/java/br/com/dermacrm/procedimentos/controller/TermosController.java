package br.com.dermacrm.procedimentos.controller;

import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.procedimentos.controller.ProcedimentosDtos.*;
import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import br.com.dermacrm.procedimentos.domain.TermoConsentimento;
import br.com.dermacrm.procedimentos.service.TermosService;
import br.com.dermacrm.procedimentos.service.TermosService.ArquivoPdf;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Termos de consentimento")
public class TermosController {

    private final TermosService termos;

    TermosController(TermosService termos) {
        this.termos = termos;
    }

    @GetMapping("/modelos-termo")
    @PreAuthorize("hasAnyAuthority('TERMO_MODELO_EDITAR', 'TERMO_ASSINAR')")
    @Operation(summary = "Modelos de termo (só os ativos, a menos que peça os inativos)")
    public List<ModeloTermoDto> listarModelos(@RequestParam(defaultValue = "false") boolean inativos) {
        return termos.listarModelos(inativos).stream().map(TermosController::dto).toList();
    }

    @PostMapping("/modelos-termo")
    @PreAuthorize("hasAuthority('TERMO_MODELO_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um modelo de termo (versão 1)")
    public ModeloTermoDto criarModelo(@Valid @RequestBody ModeloTermoRequest r) {
        return dto(termos.criarModelo(r.titulo(), r.conteudo()));
    }

    @PutMapping("/modelos-termo/{id}")
    @PreAuthorize("hasAuthority('TERMO_MODELO_EDITAR')")
    @Operation(summary = "Altera o modelo (mudar o texto sobe a versão) ou o desativa")
    public ModeloTermoDto alterarModelo(@PathVariable UUID id, @Valid @RequestBody ModeloTermoRequest r) {
        return dto(termos.alterarModelo(id, r.titulo(), r.conteudo(), r.ativo() == null || r.ativo()));
    }

    @GetMapping("/pacientes/{pacienteId}/termos")
    @PreAuthorize("hasAuthority('TERMO_LER')")
    @Operation(summary = "Termos assinados pelo paciente, com o texto (grava log de acesso)")
    public List<TermoAssinadoDto> listarTermos(@PathVariable UUID pacienteId) {
        return termos.doPaciente(pacienteId).stream().map(TermosController::dto).toList();
    }

    @GetMapping(path = "/termos/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('TERMO_LER')")
    @Operation(summary = "Baixa o termo assinado em PDF, gerado na hora (grava log de acesso)")
    public ResponseEntity<byte[]> baixarTermo(@PathVariable UUID id) {
        ArquivoPdf a = termos.pdf(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore()).header(
                HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(a.nome()).build()
                        .toString())
                .body(a.conteudo());
    }

    /** O IP vem da conexão (ou do proxy confiável), nunca do corpo da requisição. */
    @PostMapping("/pacientes/{pacienteId}/termos")
    @PreAuthorize("hasAuthority('TERMO_ASSINAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra a assinatura do paciente: nome digitado e aceite; data e IP vêm do servidor")
    public TermoAssinadoDto assinarTermo(@PathVariable UUID pacienteId, @Valid @RequestBody AssinaturaRequest r,
            HttpServletRequest requisicao) {
        return dto(termos.assinar(pacienteId, r.modeloId(), r.nomeAssinante(), requisicao.getRemoteAddr(),
                UsuarioAtual.obrigatorio().id()));
    }

    private static ModeloTermoDto dto(ModeloTermo m) {
        return new ModeloTermoDto(m.getId(), m.getTitulo(), m.getConteudo(), m.getVersaoTexto(), m.isAtivo());
    }

    private static TermoAssinadoDto dto(TermoConsentimento t) {
        return new TermoAssinadoDto(t.getId(), t.getModeloId(), t.getTitulo(), t.getVersaoTexto(), t.getConteudo(), t
                .getNomeAssinante(), t.getAssinadoEm(), t.getIp());
    }
}
