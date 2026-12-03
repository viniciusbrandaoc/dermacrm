package br.com.dermacrm.agenda.controller;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.controller.AgendaDtos.EntradaListaEsperaDto;
import br.com.dermacrm.agenda.controller.AgendaDtos.NovaEntradaListaEsperaRequest;
import br.com.dermacrm.agenda.domain.ListaEspera;
import br.com.dermacrm.agenda.domain.StatusListaEspera;
import br.com.dermacrm.agenda.service.AgendaService;
import br.com.dermacrm.agenda.service.ListaEsperaService;
import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.pacientes.PacientesApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Lista de espera")
public class ListaEsperaController {

    private final ListaEsperaService listaDeEspera;
    private final AgendaService agenda;
    private final AdministracaoApi administracao;
    private final PacientesApi pacientes;

    ListaEsperaController(ListaEsperaService listaDeEspera, AgendaService agenda, AdministracaoApi administracao,
            PacientesApi pacientes) {
        this.listaDeEspera = listaDeEspera;
        this.agenda = agenda;
        this.administracao = administracao;
        this.pacientes = pacientes;
    }

    @GetMapping("/lista-espera")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Entradas da lista de espera (ativas, por padrão)")
    public List<EntradaListaEsperaDto> listarListaDeEspera(
            @RequestParam(defaultValue = "ATIVA") StatusListaEspera status) {
        return dtos(listaDeEspera.listar(status));
    }

    @PostMapping("/lista-espera")
    @PreAuthorize("hasAuthority('AGENDA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inclui um paciente ativo na lista de espera")
    public EntradaListaEsperaDto incluirNaListaDeEspera(@Valid @RequestBody NovaEntradaListaEsperaRequest r) {
        return dtos(List.of(listaDeEspera.incluir(r.pacienteId(), r.profissionalId(), r.periodo(), r.aPartirDe(), r
                .observacao()))).getFirst();
    }

    @PostMapping("/lista-espera/{id}/remocao")
    @PreAuthorize("hasAuthority('AGENDA_EDITAR')")
    @Operation(summary = "Remove a entrada da lista de espera (a entrada fica registrada como removida)")
    public EntradaListaEsperaDto removerDaListaDeEspera(@PathVariable UUID id) {
        return dtos(List.of(listaDeEspera.remover(id))).getFirst();
    }

    @GetMapping("/agendamentos/{id}/candidatos")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Quem da lista de espera pode ocupar o horário deste agendamento")
    public List<EntradaListaEsperaDto> candidatosDoHorario(@PathVariable UUID id) {
        return dtos(listaDeEspera.candidatos(agenda.obter(id)));
    }

    /** Quem só lê a lista (enfermagem) vê o telefone mascarado: não precisa dele para o trabalho. */
    private static String telefone(String telefone, boolean completo) {
        return telefone == null || completo ? telefone : Mascara.telefone(telefone);
    }

    /** Nomes resolvidos em lote, como na agenda: uma consulta por tipo, não uma por entrada. */
    private List<EntradaListaEsperaDto> dtos(List<ListaEspera> lista) {
        boolean podeEditar = UsuarioAtual.obrigatorio().permissoes().contains(Permissao.AGENDA_EDITAR);
        Map<UUID, PacientesApi.PacienteResumo> pacs = pacientes.resumos(lista.stream().map(
                ListaEspera::getPacienteId).collect(Collectors.toSet()));
        Map<UUID, String> profs = administracao.profissionais().stream().collect(Collectors.toMap(
                AdministracaoApi.Profissional::id, AdministracaoApi.Profissional::nome));
        return lista.stream().map(e -> {
            var p = pacs.get(e.getPacienteId());
            return new EntradaListaEsperaDto(e.getId(), e.getPacienteId(), p == null ? null : p.nome(), p == null
                    ? null
                    : telefone(p.telefone(), podeEditar), e.getProfissionalId(),
                    e.getProfissionalId() == null
                            ? null
                            : profs.get(e.getProfissionalId()),
                    e.getPeriodo(), e.getAPartirDe(), e.getObservacao(), e.getStatus(), e.getCriadoEm());
        }).toList();
    }
}
