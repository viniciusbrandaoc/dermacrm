package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.controller.Dtos.*;
import br.com.dermacrm.administracao.service.EstruturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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

/** Unidades, salas e equipamentos. Desativar é PUT com ativa=false; nada é apagado. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Estrutura da clínica")
public class EstruturaController {

    private final EstruturaService estrutura;
    private final AdministracaoMapper mapper;

    EstruturaController(EstruturaService estrutura, AdministracaoMapper mapper) {
        this.estrutura = estrutura;
        this.mapper = mapper;
    }

    @GetMapping("/unidades")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Lista as unidades")
    public List<UnidadeDto> listarUnidades() {
        return mapper.unidades(estrutura.unidades());
    }

    @GetMapping("/unidades/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Detalhe de uma unidade")
    public UnidadeDto obterUnidade(@PathVariable UUID id) {
        return mapper.unidade(estrutura.unidade(id));
    }

    @PostMapping("/unidades")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma unidade")
    public UnidadeDto criarUnidade(@Valid @RequestBody UnidadeRequest r) {
        return mapper.unidade(estrutura.criarUnidade(r.nome(), r.telefone(), mapper.endereco(r.endereco())));
    }

    @PutMapping("/unidades/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @Operation(summary = "Atualiza ou desativa uma unidade")
    public UnidadeDto atualizarUnidade(@PathVariable UUID id, @Valid @RequestBody UnidadeRequest r) {
        return mapper.unidade(estrutura.atualizarUnidade(id, r.nome(), r.telefone(), mapper.endereco(r.endereco()),
                r.ativa() == null || r.ativa()));
    }

    @GetMapping("/salas")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Lista as salas, opcionalmente de uma unidade")
    public List<SalaDto> listarSalas(@RequestParam(required = false) UUID unidadeId) {
        return mapper.salas(estrutura.salas(unidadeId));
    }

    @GetMapping("/salas/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Detalhe de uma sala")
    public SalaDto obterSala(@PathVariable UUID id) {
        return mapper.sala(estrutura.sala(id));
    }

    @PostMapping("/salas")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma sala")
    public SalaDto criarSala(@Valid @RequestBody SalaRequest r) {
        return mapper.sala(estrutura.criarSala(r.unidadeId(), r.nome(), r.tipo()));
    }

    @PutMapping("/salas/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @Operation(summary = "Atualiza ou desativa uma sala")
    public SalaDto atualizarSala(@PathVariable UUID id, @Valid @RequestBody SalaRequest r) {
        return mapper.sala(estrutura.atualizarSala(id, r.unidadeId(), r.nome(), r.tipo(), r.ativa() == null || r
                .ativa()));
    }

    @GetMapping("/equipamentos")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Lista os equipamentos, opcionalmente de uma unidade")
    public List<EquipamentoDto> listarEquipamentos(@RequestParam(required = false) UUID unidadeId) {
        return mapper.equipamentos(estrutura.equipamentos(unidadeId));
    }

    @GetMapping("/equipamentos/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_LER')")
    @Operation(summary = "Detalhe de um equipamento")
    public EquipamentoDto obterEquipamento(@PathVariable UUID id) {
        return mapper.equipamento(estrutura.equipamento(id));
    }

    @PostMapping("/equipamentos")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um equipamento (ex.: laser)")
    public EquipamentoDto criarEquipamento(@Valid @RequestBody EquipamentoRequest r) {
        return mapper.equipamento(estrutura.criarEquipamento(r.unidadeId(), r.nome(), r.tipo(), r.numeroSerie()));
    }

    @PutMapping("/equipamentos/{id}")
    @PreAuthorize("hasAuthority('ESTRUTURA_EDITAR')")
    @Operation(summary = "Atualiza ou desativa um equipamento")
    public EquipamentoDto atualizarEquipamento(@PathVariable UUID id, @Valid @RequestBody EquipamentoRequest r) {
        return mapper.equipamento(estrutura.atualizarEquipamento(id, r.unidadeId(), r.nome(), r.tipo(), r
                .numeroSerie(), r.ativo() == null || r.ativo()));
    }
}
