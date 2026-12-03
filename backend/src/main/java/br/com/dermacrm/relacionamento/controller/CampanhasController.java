package br.com.dermacrm.relacionamento.controller;

import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.RegraDeRetornoDto;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.RegraDeRetornoRequest;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.RetornoProgramadoDto;
import br.com.dermacrm.relacionamento.service.CampanhasService;
import br.com.dermacrm.relacionamento.service.CampanhasService.Dados;
import br.com.dermacrm.relacionamento.service.CampanhasService.RegraView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/campanhas")
@Tag(name = "Campanhas de retorno")
public class CampanhasController {

    private final CampanhasService campanhas;

    CampanhasController(CampanhasService campanhas) {
        this.campanhas = campanhas;
    }

    @GetMapping("/regras")
    @PreAuthorize("hasAuthority('LEAD_LER')")
    @Operation(summary = "Regras de retorno da clínica, da mais recente à mais antiga")
    public List<RegraDeRetornoDto> listarRegras() {
        return campanhas.listarRegras().stream().map(CampanhasController::dto).toList();
    }

    @PostMapping("/regras")
    @PreAuthorize("hasAuthority('CAMPANHA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma regra: procedimento do catálogo, meses depois e mensagem curta sem dado clínico")
    public RegraDeRetornoDto criarRegra(@Valid @RequestBody RegraDeRetornoRequest r) {
        return dto(campanhas.criar(dados(r)));
    }

    @PutMapping("/regras/{id}")
    @PreAuthorize("hasAuthority('CAMPANHA_EDITAR')")
    @Operation(summary = "Altera meses, mensagem e ativa (o procedimento não muda)")
    public RegraDeRetornoDto atualizarRegra(@PathVariable UUID id, @Valid @RequestBody RegraDeRetornoRequest r) {
        return dto(campanhas.atualizar(id, dados(r)));
    }

    @DeleteMapping("/regras/{id}")
    @PreAuthorize("hasAuthority('CAMPANHA_EDITAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a regra (lógica, idempotente)")
    public void excluirRegra(@PathVariable UUID id) {
        campanhas.excluir(id);
    }

    @GetMapping("/retornos")
    @PreAuthorize("hasAuthority('LEAD_LER')")
    @Operation(summary = "Retornos programados (os 100 mais recentes), com data prevista e situação")
    public List<RetornoProgramadoDto> listarRetornos() {
        return campanhas.listarRetornos().stream().map(v -> {
            var r = v.retorno();
            return new RetornoProgramadoDto(r.getId(), r.getPacienteId(), r.getProcedimentoId(), v.procedimentoNome(),
                    r.getDataPrevista(), r.getMensagem(), r.getStatus(), r.getEnviadoEm());
        }).toList();
    }

    private static Dados dados(RegraDeRetornoRequest r) {
        return new Dados(r.procedimentoId(), r.mesesDepois(), r.mensagem(), r.ativa() == null || r.ativa());
    }

    private static RegraDeRetornoDto dto(RegraView v) {
        var r = v.regra();
        return new RegraDeRetornoDto(r.getId(), r.getProcedimentoId(), v.procedimentoNome(), r.getMesesDepois(), r
                .getMensagem(), r.isAtiva());
    }
}
