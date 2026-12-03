package br.com.dermacrm.relacionamento.controller;

import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.AniversarianteDto;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.NpsRequest;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.NpsRespostaDto;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.NpsResumoDto;
import br.com.dermacrm.relacionamento.domain.NpsResposta;
import br.com.dermacrm.relacionamento.service.NpsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Aniversariantes do mês e NPS. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Relacionamento")
public class RelacionamentoController {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final NpsService nps;
    private final PacientesApi pacientes;

    RelacionamentoController(NpsService nps, PacientesApi pacientes) {
        this.nps = nps;
        this.pacientes = pacientes;
    }

    @GetMapping("/aniversariantes")
    @PreAuthorize("hasAuthority('LEAD_LER') and hasAuthority('PACIENTE_LER')")
    @Operation(summary = "Pacientes ativos que fazem aniversário no mês (padrão: o mês atual)")
    public List<AniversarianteDto> aniversariantes(@RequestParam(required = false) Integer mes) {
        LocalDate hoje = LocalDate.now(FUSO);
        int m = mes == null ? hoje.getMonthValue() : Math.clamp(mes, 1, 12);
        return pacientes.aniversariantes(m).stream().map(a -> new AniversarianteDto(a.id(), a.nome(), a
                .dataNascimento(), a.dataNascimento().getDayOfMonth(),
                Period.between(a.dataNascimento(), hoje)
                        .getYears()))
                .toList();
    }

    @GetMapping("/nps")
    @PreAuthorize("hasAuthority('LEAD_LER') and hasAuthority('PACIENTE_LER')")
    @Operation(summary = "Média do NPS e as respostas mais recentes")
    public NpsResumoDto resumoDoNps() {
        List<NpsResposta> recentes = nps.recentes();
        Map<UUID, PacientesApi.PacienteResumo> nomes = pacientes.resumos(recentes.stream().map(
                NpsResposta::getPacienteId).collect(Collectors.toSet()));
        return new NpsResumoDto(nps.media(), nps.total(), recentes.stream().map(r -> {
            var p = nomes.get(r.getPacienteId());
            return new NpsRespostaDto(r.getId(), r.getPacienteId(), p == null ? null : p.nome(), r.getNota(), r
                    .getComentario(), r.getCriadoEm());
        }).toList());
    }

    @PostMapping("/nps")
    @PreAuthorize("hasAuthority('LEAD_EDITAR') and hasAuthority('PACIENTE_LER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra a nota (0 a 10) e o comentário de um paciente")
    public NpsRespostaDto registrarNps(@Valid @RequestBody NpsRequest r) {
        NpsResposta n = nps.registrar(r.pacienteId(), r.nota(), r.comentario());
        return new NpsRespostaDto(n.getId(), n.getPacienteId(), null, n.getNota(), n.getComentario(), n
                .getCriadoEm());
    }
}
