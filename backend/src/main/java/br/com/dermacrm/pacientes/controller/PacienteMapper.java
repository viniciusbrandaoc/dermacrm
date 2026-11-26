package br.com.dermacrm.pacientes.controller;

import br.com.dermacrm.pacientes.adapter.ConsultaCep;
import br.com.dermacrm.pacientes.controller.PacienteDtos.*;
import br.com.dermacrm.pacientes.domain.Paciente;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface PacienteMapper {

    @Mapping(target = "ativo", expression = "java(r.ativo() == null || r.ativo())")
    @Mapping(target = "consentimentoLgpd", expression = "java(Boolean.TRUE.equals(r.consentimentoLgpd()))")
    @Mapping(target = "consentimentoImagem", expression = "java(Boolean.TRUE.equals(r.consentimentoImagem()))")
    Paciente.Dados dados(PacienteRequest r);

    @Mapping(target = "idade", expression = "java(idade(p.getDataNascimento()))")
    @Mapping(target = "cpf", expression = "java(cpf)")
    PacienteDto paciente(Paciente p, @Context String cpf);

    @Mapping(target = "idade", expression = "java(idade(p.getDataNascimento()))")
    @Mapping(target = "cpfMascarado", expression = "java(p.getCpfCifrado() == null ? null : cpfMascarado)")
    PacienteResumoDto resumo(Paciente p, @Context String cpfMascarado);

    EnderecoCepDto endereco(ConsultaCep.Endereco e);

    default int idade(LocalDate nascimento) {
        return Period.between(nascimento, LocalDate.now(ZoneId.of("America/Sao_Paulo"))).getYears();
    }
}
