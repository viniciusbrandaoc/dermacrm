package br.com.dermacrm.compartilhado.seguranca;

import static br.com.dermacrm.compartilhado.seguranca.Permissao.*;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Único lugar que diz o que cada perfil pode fazer (seção 6.1). Calculado no servidor a cada
 * requisição a partir dos perfis do token: mudar aqui vale na hora, sem reemitir token.
 */
public final class Permissoes {

    private static final Map<Perfil, Set<Permissao>> POR_PERFIL = new EnumMap<>(Perfil.class);

    // O administrador cuida de usuários, configuração e relatórios: lê o financeiro, nunca cria nem
    // edita.
    static {
        POR_PERFIL.put(Perfil.ADMINISTRADOR, EnumSet.of(CLINICA_LER, CLINICA_EDITAR, ESTRUTURA_LER, ESTRUTURA_EDITAR,
                USUARIO_LER, USUARIO_EDITAR, PARAMETRO_LER, PARAMETRO_EDITAR, AUDITORIA_LER, RELATORIO_GERENCIAL,
                LEAD_LER, LEAD_EDITAR, CAMPANHA_EDITAR, CATALOGO_LER, CATALOGO_EDITAR, TERMO_MODELO_EDITAR,
                FINANCEIRO_LER, ORCAMENTO_LER, COBRANCA_LER,
                PAINEL_AGENDA, PAINEL_FALTAS, PAINEL_RETENCAO, PAINEL_CONVERSAO, PAINEL_RECEITA,
                LGPD_ADMINISTRAR));
        POR_PERFIL.put(Perfil.DERMATOLOGISTA, EnumSet.of(CLINICA_LER, ESTRUTURA_LER, PACIENTE_LER, PACIENTE_EDITAR,
                AGENDA_LER, AGENDA_EDITAR, PRONTUARIO_LER, PRONTUARIO_EDITAR, PROCEDIMENTO_REGISTRAR, PACOTE_LER,
                PACOTE_VENDER, CATALOGO_LER, CATALOGO_EDITAR, TERMO_MODELO_EDITAR, TERMO_ASSINAR, TERMO_LER,
                ORCAMENTO_LER,
                LEAD_LER, LEAD_EDITAR, CAMPANHA_EDITAR, PAINEL_AGENDA, PAINEL_FALTAS, PAINEL_RETENCAO,
                LGPD_EXPORTAR));
        POR_PERFIL.put(Perfil.ENFERMAGEM, EnumSet.of(CLINICA_LER, ESTRUTURA_LER, PACIENTE_LER, AGENDA_LER,
                PRONTUARIO_LER_LIMITADO, PROCEDIMENTO_REGISTRAR, PACOTE_LER, CATALOGO_LER,
                TERMO_ASSINAR, TERMO_LER, PAINEL_AGENDA));
        POR_PERFIL.put(Perfil.RECEPCAO, EnumSet.of(CLINICA_LER, ESTRUTURA_LER, PACIENTE_LER, PACIENTE_EDITAR,
                AGENDA_LER, AGENDA_EDITAR, LEAD_LER, LEAD_EDITAR, CAMPANHA_EDITAR, PACOTE_LER, PACOTE_VENDER,
                CATALOGO_LER,
                TERMO_ASSINAR, ORCAMENTO_LER, ORCAMENTO_EDITAR, COBRANCA_LER, COBRANCA_CRIAR,
                PAINEL_AGENDA, PAINEL_FALTAS, PAINEL_CONVERSAO));
        POR_PERFIL.put(Perfil.FINANCEIRO, EnumSet.of(CLINICA_LER, ESTRUTURA_LER, PACIENTE_LER, PACOTE_LER,
                PACOTE_VENDER, CATALOGO_LER, FINANCEIRO_LER, FINANCEIRO_EDITAR, ORCAMENTO_LER, ORCAMENTO_EDITAR,
                COBRANCA_LER, COBRANCA_CRIAR, PAINEL_AGENDA, PAINEL_FALTAS, PAINEL_RETENCAO, PAINEL_CONVERSAO,
                PAINEL_RECEITA));
    }

    private Permissoes() {
    }

    public static Set<Permissao> de(Perfil perfil) {
        return EnumSet.copyOf(POR_PERFIL.get(perfil));
    }

    public static Set<Permissao> de(Collection<Perfil> perfis) {
        Set<Permissao> todas = EnumSet.noneOf(Permissao.class);
        perfis.forEach(p -> todas.addAll(POR_PERFIL.get(p)));
        return todas;
    }
}
