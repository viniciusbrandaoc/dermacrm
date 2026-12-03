package br.com.dermacrm.prontuario.controller;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi.DadosClinicos;
import br.com.dermacrm.prontuario.controller.ProntuarioDtos.*;
import br.com.dermacrm.prontuario.domain.CamposDaAnamnese;
import br.com.dermacrm.prontuario.domain.Evolucao;
import br.com.dermacrm.prontuario.domain.TipoFoto;
import br.com.dermacrm.prontuario.service.ProntuarioService;
import br.com.dermacrm.prontuario.service.ProntuarioService.FotoComUrl;
import br.com.dermacrm.prontuario.service.ProntuarioService.LesaoComFotos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.LocalDate;
import java.time.Period;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Prontuário dermatológico. Leitura: dermatologista (completa) e enfermagem (limitada). Escrita:
 * dermatologista; foto também pela enfermagem, que registra procedimentos. Recepção, financeiro e
 * administrador recebem 403 em tudo.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Prontuário")
public class ProntuarioController {

    static final String LER = "hasAnyAuthority('PRONTUARIO_LER', 'PRONTUARIO_LER_LIMITADO')";
    static final String EDITAR = "hasAuthority('PRONTUARIO_EDITAR')";
    static final String ENVIAR_FOTO = "hasAuthority('PRONTUARIO_EDITAR') or (hasAuthority('PROCEDIMENTO_REGISTRAR')"
            + " and hasAuthority('PRONTUARIO_LER_LIMITADO'))";

    private final ProntuarioService prontuario;
    private final AdministracaoApi administracao;

    ProntuarioController(ProntuarioService prontuario, AdministracaoApi administracao) {
        this.prontuario = prontuario;
        this.administracao = administracao;
    }

    @GetMapping("/pacientes/{pacienteId}/prontuario")
    @PreAuthorize(LER)
    @Operation(summary = "Prontuário do paciente (anamnese e evoluções só na leitura completa)")
    public ProntuarioDto abrirProntuario(@PathVariable UUID pacienteId) {
        var p = prontuario.abrir(pacienteId);
        return new ProntuarioDto(paciente(p.paciente()), p.limitado(), p.anamnese() == null
                ? null
                : anamnese(p.anamnese()), p.versaoAnamnese(), p.evolucoes() == null ? null : evolucoes(p.evolucoes()),
                p.lesoes().stream().map(ProntuarioController::lesao).toList());
    }

    @GetMapping("/pacientes/{pacienteId}/prontuario/evolucoes-resumo")
    @PreAuthorize("hasAuthority('PRONTUARIO_LER')")
    @Operation(summary = "Evoluções assinadas (data, profissional e hipótese) para a linha do tempo")
    public List<EvolucaoResumoDto> evolucoesResumo(@PathVariable UUID pacienteId) {
        return evolucoes(prontuario.evolucoesAssinadas(pacienteId)).stream().map(e -> new EvolucaoResumoDto(e.id(), e
                .assinadaEm(), e.profissionalNome(), e.hipoteseCid(), e.hipoteseDescricao())).toList();
    }

    @PutMapping("/pacientes/{pacienteId}/anamnese")
    @PreAuthorize(EDITAR)
    @Operation(summary = "Grava a anamnese (cria na primeira vez)")
    public AnamneseSalvaDto salvarAnamnese(@PathVariable UUID pacienteId,
            @Valid @RequestBody SalvarAnamneseRequest r) {
        var c = r.campos();
        var salva = prontuario.salvarAnamnese(pacienteId, r.versao(), new CamposDaAnamnese(c.queixaPrincipal(), c
                .exposicaoSolar(), c.usaFotoprotetor(), c.historicoFamiliarCancerPele(),
                c
                        .historicoPessoalCancerPele(),
                c.medicamentosEmUso(), c.comorbidades(), c.cirurgiasPrevias(),
                c.tratamentosAnteriores(), c.habitos(), c.observacoes()));
        return new AnamneseSalvaDto(anamnese(salva.campos()), salva.versao());
    }

    @PostMapping("/pacientes/{pacienteId}/evolucoes")
    @PreAuthorize(EDITAR)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra uma evolução como rascunho")
    public EvolucaoDto registrarEvolucao(@PathVariable UUID pacienteId, @Valid @RequestBody EvolucaoRequest r) {
        return evolucoes(List.of(prontuario.registrarEvolucao(pacienteId, r.agendamentoId(),
                new Evolucao.Conteudo(r.queixa(), r.exameFisico(), r.hipoteseCid(), r.hipoteseDescricao(), r
                        .conduta(), r.prescricao()))))
                .getFirst();
    }

    @PutMapping("/evolucoes/{id}")
    @PreAuthorize(EDITAR)
    @Operation(summary = "Edita o rascunho (só o autor)")
    public EvolucaoDto alterarEvolucao(@PathVariable UUID id, @Valid @RequestBody AlterarEvolucaoRequest r) {
        return evolucoes(List.of(prontuario.alterarEvolucao(id, r.versao(), new Evolucao.Conteudo(r.queixa(), r
                .exameFisico(), r.hipoteseCid(), r.hipoteseDescricao(), r.conduta(), r.prescricao())))).getFirst();
    }

    @PostMapping("/evolucoes/{id}/assinatura")
    @PreAuthorize(EDITAR)
    @Operation(summary = "Assina a evolução, que fica imutável (só o autor)")
    public EvolucaoDto assinarEvolucao(@PathVariable UUID id) {
        return evolucoes(List.of(prontuario.assinarEvolucao(id))).getFirst();
    }

    @PostMapping("/evolucoes/{id}/invalidacao")
    @PreAuthorize(EDITAR)
    @Operation(summary = "Invalida a evolução com motivo; ela continua no histórico (só o autor)")
    public EvolucaoDto invalidarEvolucao(@PathVariable UUID id, @Valid @RequestBody InvalidarEvolucaoRequest r) {
        return evolucoes(List.of(prontuario.invalidarEvolucao(id, r.motivo()))).getFirst();
    }

    @PostMapping("/pacientes/{pacienteId}/lesoes")
    @PreAuthorize(EDITAR)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Marca uma lesão no mapa corporal")
    public LesaoDto marcarLesao(@PathVariable UUID pacienteId, @Valid @RequestBody NovaLesaoRequest r) {
        return lesao(new LesaoComFotos(prontuario.marcarLesao(pacienteId, r.vista(), r.x(), r.y(), r.regiao(), r
                .descricao()), 0, null));
    }

    @PutMapping("/lesoes/{id}")
    @PreAuthorize(EDITAR)
    @Operation(summary = "Altera região, descrição ou situação da lesão")
    public LesaoDto alterarLesao(@PathVariable UUID id, @Valid @RequestBody AlterarLesaoRequest r) {
        var l = prontuario.alterarLesao(id, r.versao(), r.regiao(), r.descricao(), r.situacao());
        var fotos = prontuario.fotosSemUrl(id);
        return lesao(new LesaoComFotos(l, fotos.size(), fotos.isEmpty() ? null : fotos.getLast().getTiradaEm()));
    }

    @GetMapping("/lesoes/{id}/fotos")
    @PreAuthorize(LER)
    @Operation(summary = "Fotos da lesão em ordem de data, com URLs assinadas de 5 minutos")
    public List<FotoDto> listarFotos(@PathVariable UUID id) {
        return prontuario.fotos(id).stream().map(ProntuarioController::foto).toList();
    }

    @PostMapping(path = "/lesoes/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(ENVIAR_FOTO)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envia uma foto (JPEG ou PNG, até 20 MB); o EXIF é removido antes de gravar")
    public FotoDto enviarFoto(@PathVariable UUID id, @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam TipoFoto tipo, @RequestParam(required = false) LocalDate tiradaEm,
            @RequestParam(required = false) String observacao) throws IOException {
        if (arquivo.isEmpty()) {
            throw new Erros.RegraViolada("arquivo-vazio", "Escolha uma foto.");
        }
        if (observacao != null && observacao.length() > 500) {
            throw new Erros.RegraViolada("observacao-longa", "A observação tem no máximo 500 caracteres.");
        }
        return foto(prontuario.enviarFoto(id, arquivo.getBytes(), tipo, tiradaEm, observacao));
    }

    private List<EvolucaoDto> evolucoes(List<Evolucao> lista) {
        UUID eu = UsuarioAtual.obrigatorio().id();
        Map<UUID, String> nomes = new HashMap<>();
        lista.stream().map(Evolucao::getProfissionalId).distinct().forEach(id -> nomes.put(id, administracao
                .profissional(id).map(AdministracaoApi.Profissional::nome).orElse("Profissional")));
        return lista.stream().map(e -> new EvolucaoDto(e.getId(), e.getAgendamentoId(), e.getProfissionalId(), nomes
                .get(e.getProfissionalId()), e.getQueixa(), e.getExameFisico(), e.getHipoteseCid(),
                e
                        .getHipoteseDescricao(),
                e.getConduta(), e.getPrescricao(), e.getStatus(), e.getCriadoEm(), e
                        .getAssinadaEm(),
                e.getInvalidadaEm(), e.getMotivoInvalidacao(), e.getProfissionalId()
                        .equals(eu),
                e.getVersao())).toList();
    }

    private static PacienteDoProntuarioDto paciente(DadosClinicos d) {
        Integer idade = d.dataNascimento() == null
                ? null
                : Period.between(d.dataNascimento(), LocalDate.now())
                        .getYears();
        return new PacienteDoProntuarioDto(d.id(), d.nome(), d.dataNascimento(), idade, d.sexo(), d.fototipo(), d
                .alergias(), d.convenio(), d.ativo());
    }

    private static AnamneseDto anamnese(CamposDaAnamnese a) {
        return new AnamneseDto(a.queixaPrincipal(), a.exposicaoSolar(), a.usaFotoprotetor(), a
                .historicoFamiliarCancerPele(), a.historicoPessoalCancerPele(), a.medicamentosEmUso(),
                a
                        .comorbidades(),
                a.cirurgiasPrevias(), a.tratamentosAnteriores(), a.habitos(), a.observacoes());
    }

    private static LesaoDto lesao(LesaoComFotos c) {
        var l = c.lesao();
        return new LesaoDto(l.getId(), l.getVista(), l.getPosX(), l.getPosY(), l.getRegiao(),
                c.semTexto() ? null : l.getDescricao(), l
                        .getSituacao(),
                c.quantidadeDeFotos(), c.ultimaFoto(), l.getCriadoEm(), l.getVersao());
    }

    private static FotoDto foto(FotoComUrl f) {
        var d = f.foto();
        return new FotoDto(d.getId(), d.getLesaoId(), d.getTipo(), d.getTiradaEm(),
                f.semTexto() ? null : d.getObservacao(), d
                        .getLargura(),
                d.getAltura(), f.url(), f.urlMiniatura(), d.getCriadoEm());
    }
}
