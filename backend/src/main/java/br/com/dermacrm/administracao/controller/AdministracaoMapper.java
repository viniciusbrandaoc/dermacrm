package br.com.dermacrm.administracao.controller;

import br.com.dermacrm.administracao.controller.Dtos.*;
import br.com.dermacrm.administracao.domain.Clinica;
import br.com.dermacrm.administracao.domain.DadosProfissionais;
import br.com.dermacrm.administracao.domain.Endereco;
import br.com.dermacrm.administracao.domain.Equipamento;
import br.com.dermacrm.administracao.domain.Sala;
import br.com.dermacrm.administracao.domain.Unidade;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.service.AutenticacaoService.UsuarioLogado;
import br.com.dermacrm.administracao.service.ClinicaService.Parametro;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Entidade e resultado de serviço para DTO (MapStruct gera a implementação na compilação). */
@Mapper
interface AdministracaoMapper {

    ClinicaDto clinica(Clinica c);

    UnidadeDto unidade(Unidade u);

    List<UnidadeDto> unidades(List<Unidade> u);

    SalaDto sala(Sala s);

    List<SalaDto> salas(List<Sala> s);

    EquipamentoDto equipamento(Equipamento e);

    List<EquipamentoDto> equipamentos(List<Equipamento> e);

    @Mapping(target = "senhaDefinida", expression = "java(u.getSenhaHash() != null)")
    UsuarioDto usuario(Usuario u);

    List<UsuarioDto> usuarios(List<Usuario> u);

    UsuarioLogadoDto usuarioLogado(UsuarioLogado u);

    ParametroDto parametro(Parametro p);

    List<ParametroDto> parametros(List<Parametro> p);

    Endereco endereco(EnderecoDto e);

    EnderecoDto enderecoDto(Endereco e);

    DadosProfissionais profissional(DadosProfissionaisDto d);

    DadosProfissionaisDto profissionalDto(DadosProfissionais d);
}
