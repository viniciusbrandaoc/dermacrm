package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.controller.Dtos.*;
import br.com.dermacrm.administracao.service.UsuarioService;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.compartilhado.seguranca.Permissoes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Arrays;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Usuários")
public class UsuarioController {

    private final UsuarioService usuarios;
    private final AdministracaoMapper mapper;

    UsuarioController(UsuarioService usuarios, AdministracaoMapper mapper) {
        this.usuarios = usuarios;
        this.mapper = mapper;
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasAuthority('USUARIO_LER')")
    @Operation(summary = "Lista os usuários da clínica")
    public List<UsuarioDto> listarUsuarios() {
        return mapper.usuarios(usuarios.listar());
    }

    @GetMapping("/usuarios/{id}")
    @PreAuthorize("hasAuthority('USUARIO_LER')")
    @Operation(summary = "Detalhe de um usuário")
    public UsuarioDto obterUsuario(@PathVariable UUID id) {
        return mapper.usuario(usuarios.obter(id));
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um usuário e envia o convite por email")
    public UsuarioDto criarUsuario(@Valid @RequestBody UsuarioRequest r) {
        return mapper.usuario(usuarios.criar(r.nome(), r.email(), r.perfis(), mapper.profissional(r.profissional())));
    }

    @PutMapping("/usuarios/{id}")
    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    @Operation(summary = "Atualiza perfis e dados ou desativa um usuário")
    public UsuarioDto atualizarUsuario(@PathVariable UUID id, @Valid @RequestBody UsuarioRequest r) {
        return mapper.usuario(usuarios.atualizar(id, r.nome(), r.email(), r.perfis(), mapper.profissional(r
                .profissional()), r.ativo() == null || r.ativo()));
    }

    @PostMapping("/usuarios/{id}/totp/redefinir")
    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Obriga o usuário a configurar o segundo fator de novo")
    public void redefinirTotp(@PathVariable UUID id) {
        usuarios.redefinirTotp(id);
    }

    @PostMapping("/usuarios/{id}/convite")
    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Reenvia o convite de quem ainda não definiu a senha")
    public void reenviarConvite(@PathVariable UUID id) {
        usuarios.reenviarConvite(id);
    }

    @GetMapping("/perfis")
    @PreAuthorize("hasAuthority('USUARIO_LER')")
    @Operation(summary = "Os cinco perfis e as permissões de cada um")
    public List<PerfilDto> listarPerfis() {
        return Arrays.stream(Perfil.values()).map(p -> new PerfilDto(p, p.exigeTotp(), Permissoes.de(p))).toList();
    }
}
