package br.com.dermacrm.pacientes.controller;

import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.compartilhado.web.Pagina;
import br.com.dermacrm.pacientes.adapter.ConsultaCep;
import br.com.dermacrm.pacientes.controller.PacienteDtos.*;
import br.com.dermacrm.pacientes.service.PacienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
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

/** Cadastro de pacientes. Desativar é PUT com ativo=false; paciente nunca é apagado. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Pacientes")
public class PacienteController {

    private final PacienteService pacientes;
    private final PacienteMapper mapper;
    private final ConsultaCep cep;

    PacienteController(PacienteService pacientes, PacienteMapper mapper, ConsultaCep cep) {
        this.pacientes = pacientes;
        this.mapper = mapper;
        this.cep = cep;
    }

    @GetMapping("/pacientes")
    @PreAuthorize("hasAuthority('PACIENTE_LER')")
    @Operation(summary = "Busca por nome, CPF ou telefone, paginada")
    public Pagina<PacienteResumoDto> buscarPacientes(@RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "false") boolean incluirInativos,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return Pagina.de(pacientes.buscar(busca, incluirInativos, pagina, tamanho),
                p -> mapper.resumo(p, Mascara.cpf(pacientes.cpfDe(p))));
    }

    @GetMapping("/pacientes/{id}")
    @PreAuthorize("hasAuthority('PACIENTE_LER')")
    @Operation(summary = "Cadastro completo do paciente")
    public PacienteDto obterPaciente(@PathVariable UUID id) {
        var p = pacientes.obter(id);
        return mapper.paciente(p, pacientes.cpfDe(p));
    }

    @PostMapping("/pacientes")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um paciente")
    public PacienteDto criarPaciente(@Valid @RequestBody PacienteRequest r) {
        var p = pacientes.criar(mapper.dados(r), r.cpf());
        return mapper.paciente(p, pacientes.cpfDe(p));
    }

    @PutMapping("/pacientes/{id}")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @Operation(summary = "Atualiza ou desativa um paciente")
    public PacienteDto atualizarPaciente(@PathVariable UUID id, @Valid @RequestBody PacienteRequest r) {
        var p = pacientes.atualizar(id, mapper.dados(r), r.cpf());
        return mapper.paciente(p, pacientes.cpfDe(p));
    }

    @GetMapping("/cep/{cep}")
    @PreAuthorize("hasAuthority('PACIENTE_EDITAR')")
    @Operation(summary = "Endereço pelo CEP (ViaCEP)")
    public EnderecoCepDto consultarCep(@PathVariable String cep) {
        if (!cep.matches("^\\d{8}$")) {
            throw new Erros.RegraViolada("cep-invalido", "CEP com 8 dígitos.");
        }
        return this.cep.buscar(cep).map(mapper::endereco).orElseThrow(() -> new Erros.NaoEncontrado("CEP"));
    }
}
