package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.controller.Dtos.*;
import br.com.dermacrm.administracao.service.ClinicaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Clínica")
public class ClinicaController {

    private final ClinicaService clinicas;
    private final AdministracaoMapper mapper;

    ClinicaController(ClinicaService clinicas, AdministracaoMapper mapper) {
        this.clinicas = clinicas;
        this.mapper = mapper;
    }

    @GetMapping("/clinica")
    @PreAuthorize("hasAuthority('CLINICA_LER')")
    @Operation(summary = "Dados da clínica do usuário")
    public ClinicaDto obterClinica() {
        return mapper.clinica(clinicas.atual());
    }

    @PutMapping("/clinica")
    @PreAuthorize("hasAuthority('CLINICA_EDITAR')")
    @Operation(summary = "Atualiza os dados da clínica, inclusive o encarregado de dados (DPO)")
    public ClinicaDto atualizarClinica(@Valid @RequestBody ClinicaRequest r) {
        return mapper.clinica(clinicas.atualizar(r.nome(), r.cnpj(), r.telefone(), r.email(), r.dpoNome(),
                r.dpoEmail()));
    }

    @GetMapping("/parametros")
    @PreAuthorize("hasAuthority('PARAMETRO_LER')")
    @Operation(summary = "Parâmetros da clínica com valor atual e padrão")
    public List<ParametroDto> listarParametros() {
        return mapper.parametros(clinicas.parametros());
    }

    @PutMapping("/parametros/{chave}")
    @PreAuthorize("hasAuthority('PARAMETRO_EDITAR')")
    @Operation(summary = "Altera um parâmetro conhecido")
    public ParametroDto alterarParametro(@PathVariable String chave, @Valid @RequestBody ParametroRequest r) {
        return mapper.parametro(clinicas.alterarParametro(chave, r.valor()));
    }
}
