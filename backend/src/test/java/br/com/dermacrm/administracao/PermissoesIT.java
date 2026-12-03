package br.com.dermacrm.administracao;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Matriz de permissões: cada endpoint protegido × cada um dos cinco perfis, mais sem token. O teste
 * {@link #todoEndpointDaApiEstaNaMatriz} obriga quem cria endpoint novo a acrescentar a linha aqui.
 */
@TesteDeIntegracao
@org.springframework.context.annotation.Import(br.com.dermacrm.financeiro.FinanceiroDeTeste.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PermissoesIT {

    /** Orçamentos e cobrança da clínica de teste; preenchido em {@link #preparar()}. */
    static br.com.dermacrm.financeiro.FinanceiroDeTeste.Ids FIN;

    record Caso(HttpMethod metodo, String modelo, String corpo, Set<Perfil> permitidos) {
        String uri(ClinicaDeTeste c) {
            return preencher(modelo, c);
        }

        String preencher(String texto, ClinicaDeTeste c) {
            return texto.replace("{unidade}", c.unidadeId().toString()).replace("{sala}", c.salaId().toString())
                    .replace("{equipamento}", c.equipamentoId().toString())
                    .replace("{parametro}", "agenda.duracao-padrao-minutos")
                    .replace("{paciente}", c.pacienteId().toString())
                    .replace("{cep}", "70390000")
                    .replace("{agendamento}", c.agendamentoId().toString())
                    .replace("{profissional}", c.usuario(DERMATOLOGISTA).id().toString())
                    .replace("{sala}", c.salaId().toString())
                    .replace("{lesao}", c.lesaoId().toString())
                    .replace("{evolucao}", c.evolucaoId().toString())
                    .replace("{entrada}", c.listaEsperaId().toString())
                    .replace("{procedimento}", c.procedimentoId().toString())
                    .replace("{produto}", c.produtoId().toString())
                    .replace("{pacote}", c.pacoteId().toString())
                    .replace("{orcamentoexcluir}", FIN.orcamentoParaExcluirId().toString())
                    .replace("{orcamento}", FIN.orcamentoId().toString())
                    .replace("{cobranca}", FIN.cobrancaId().toString())
                    .replace("{modelo}", c.modeloTermoId().toString())
                    .replace("{lead}", c.leadId().toString())
                    .replace("{convertido}", c.leadConvertidoId().toString())
                    .replace("{mensagem}", c.mensagemId().toString())
                    .replace("{usuario}", c.alvo().id().toString());
        }

        String padrao() {
            return metodo + " " + modelo.replaceAll("\\{[a-z]+\\}", "{id}").replaceAll("\\?.*", "");
        }
    }

    static final Set<Perfil> TODOS = EnumSet.allOf(Perfil.class);
    static final Set<Perfil> ADMIN = EnumSet.of(ADMINISTRADOR);
    /** Exportação do titular: o dado inclui prontuário, então só dermatologia. */
    static final Set<Perfil> EXPORTA_DADOS = EnumSet.of(DERMATOLOGISTA);
    static final String PEDIDO_DO_TITULAR = "{\"campo\":\"TELEFONE\",\"valorPedido\":\"(61) 98888-0000\"}";
    static final Set<Perfil> LE_PACIENTE = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM, RECEPCAO, FINANCEIRO);
    static final Set<Perfil> EDITA_PACIENTE = EnumSet.of(DERMATOLOGISTA, RECEPCAO);
    static final Set<Perfil> LE_AGENDA = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM, RECEPCAO);
    static final Set<Perfil> EDITA_AGENDA = EnumSet.of(DERMATOLOGISTA, RECEPCAO);
    static final Set<Perfil> LE_PRONTUARIO = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM);
    static final Set<Perfil> EDITA_PRONTUARIO = EnumSet.of(DERMATOLOGISTA);
    static final Set<Perfil> LE_CATALOGO = EnumSet.allOf(Perfil.class);
    static final Set<Perfil> EDITA_CATALOGO = EnumSet.of(ADMINISTRADOR, DERMATOLOGISTA);
    static final Set<Perfil> LE_PACOTE = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM, RECEPCAO, FINANCEIRO);
    static final Set<Perfil> VENDE_PACOTE = EnumSet.of(DERMATOLOGISTA, RECEPCAO, FINANCEIRO);
    static final Set<Perfil> REGISTRA_PROCEDIMENTO = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM);
    static final Set<Perfil> EDITA_MODELO = EnumSet.of(ADMINISTRADOR, DERMATOLOGISTA);
    static final Set<Perfil> ASSINA_TERMO = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM, RECEPCAO);
    static final Set<Perfil> LE_TERMO = EnumSet.of(DERMATOLOGISTA, ENFERMAGEM);
    static final Set<Perfil> LE_MODELO = EnumSet.of(ADMINISTRADOR, DERMATOLOGISTA, ENFERMAGEM, RECEPCAO);
    static final Set<Perfil> LE_ORCAMENTO = EnumSet.of(ADMINISTRADOR, DERMATOLOGISTA, RECEPCAO, FINANCEIRO);
    /** O administrador só lê o financeiro como relatório gerencial (seção 6.1); não cria nem edita. */
    static final Set<Perfil> EDITA_ORCAMENTO = EnumSet.of(RECEPCAO, FINANCEIRO);
    static final Set<Perfil> DECIDE_FINANCEIRO = EnumSet.of(FINANCEIRO);
    static final Set<Perfil> LE_FINANCEIRO = EnumSet.of(ADMINISTRADOR, FINANCEIRO);
    static final Set<Perfil> LE_COBRANCA = EnumSet.of(ADMINISTRADOR, RECEPCAO, FINANCEIRO);
    static final Set<Perfil> COBRANCA = EnumSet.of(RECEPCAO, FINANCEIRO);
    static final String ORCAMENTO = "{\"pacienteId\":\"{paciente}\",\"validade\":\"2035-12-31\",\"desconto\":10,\"itens\":[{\"procedimentoId\":\"{procedimento}\",\"quantidade\":2}]}";
    static final String COBRANCA_NOVA = "{\"pacienteId\":\"{paciente}\",\"descricao\":\"Teste\",\"valor\":50.00,\"forma\":\"PIX\",\"vencimento\":\"2035-12-31\"}";
    static final String PROCEDIMENTO = "{\"nome\":\"Procedimento X%s\",\"categoria\":\"ESTETICO\",\"duracaoMinutos\":30,\"preco\":100.00}";
    static final String PRODUTO = "{\"nome\":\"Produto X%s\",\"unidadeMedida\":\"mL\"}";
    static final String VENDA_PACOTE = "{\"procedimentoId\":\"{procedimento}\",\"quantidade\":3,\"valorTotal\":500.00,\"validade\":\"2035-12-31\"}";
    static final String PRODUTO_APLICADO = "{\"produtoId\":\"{produto}\",\"lote\":\"L1\",\"validade\":\"2035-12-31\",\"quantidade\":1.5}";
    static final String MODELO_TERMO = "{\"titulo\":\"Termo X%s\",\"conteudo\":\"Texto\"}";
    static final String ASSINATURA = "{\"modeloId\":\"{modelo}\",\"nomeAssinante\":\"Paciente Fictício\",\"aceite\":true}";
    /** Leads, mensagens, NPS e aniversariantes: leitura e escrita para os mesmos três perfis. */
    static final Set<Perfil> CRM = EnumSet.of(ADMINISTRADOR, DERMATOLOGISTA, RECEPCAO);
    /** Mexe em dado do paciente (lê pacientes, cria cadastro ou muda a agenda): sem o administrador. */
    static final Set<Perfil> CRM_COM_PACIENTE = EnumSet.of(DERMATOLOGISTA, RECEPCAO);
    /** Corpo especial: o caso manda uma foto em multipart em vez de JSON. */
    static final String FOTO = "<foto>";
    /** Corpo especial: o caso manda um laudo PDF em multipart. */
    static final String LAUDO = "<laudo>";
    static final String RECEITA = "{\"itens\":[{\"medicamento\":\"Protetor solar\",\"posologia\":\"Aplicar de manhã\",\"quantidade\":\"1 frasco\",\"uso\":\"TOPICO\"}]}";
    static final String ATESTADO = "{\"diasAfastamento\":1,\"data\":\"2031-01-06\"}";
    static final String AGENDAMENTO = "{\"pacienteId\":\"{paciente}\",\"profissionalId\":\"{profissional}\",\"salaId\":\"{sala}\",\"tipo\":\"CONSULTA\",\"inicio\":\"2032-02-02T13:00:00Z\",\"fim\":\"2032-02-02T13:30:00Z\"}";
    static final String ALTERAR_AGENDAMENTO = "{\"versao\":0,\"profissionalId\":\"{profissional}\",\"salaId\":\"{sala}\",\"tipo\":\"CONSULTA\",\"inicio\":\"2031-01-06T13:00:00Z\",\"fim\":\"2031-01-06T13:30:00Z\"}";
    static final String ENTRADA_LISTA_ESPERA = "{\"pacienteId\":\"{paciente}\",\"periodo\":\"QUALQUER\",\"aPartirDe\":\"2040-01-01\"}";
    static final String REGRA = "{\"procedimentoId\":\"{procedimento}\",\"mesesDepois\":3,\"mensagem\":\"Hora de agendar o seu retorno.\"}";
    static final String LEAD = "{\"nome\":\"Lead Teste\",\"telefone\":\"(61) 96666-0000\",\"origem\":\"SITE\"}";
    static final String PACIENTE = "{\"nome\":\"Paciente X\",\"dataNascimento\":\"1990-01-01\",\"sexo\":\"FEMININO\",\"telefone\":\"(61) 99999-1111\"}";

    static final String UNIDADE = "{\"nome\":\"Unidade X%s\",\"endereco\":{}}";
    static final String SALA = "{\"unidadeId\":\"%s\",\"nome\":\"Sala X\",\"tipo\":\"CONSULTORIO\"}";
    static final String EQUIPAMENTO = "{\"unidadeId\":\"%s\",\"nome\":\"Laser\",\"tipo\":\"LASER\"}";
    static final String USUARIO = "{\"nome\":\"Novo\",\"email\":\"novo-%s@teste.dermacrm.local\",\"perfis\":[\"RECEPCAO\"]}";
    static final String USUARIO_EDITAR = "{\"nome\":\"Editado\",\"email\":\"%s\",\"perfis\":[\"RECEPCAO\"]}";

    static List<Caso> casos() {
        return List.of(new Caso(HttpMethod.GET, "/api/v1/auth/eu", null, TODOS),
                new Caso(HttpMethod.GET, "/api/v1/clinica", null, TODOS),
                new Caso(HttpMethod.PUT, "/api/v1/clinica", "{\"nome\":\"Clínica Editada\"}", ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/parametros", null, ADMIN),
                new Caso(HttpMethod.PUT, "/api/v1/parametros/{parametro}", "{\"valor\":\"40\"}",
                        ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/unidades", null, TODOS),
                new Caso(HttpMethod.GET, "/api/v1/unidades/{unidade}", null, TODOS),
                new Caso(HttpMethod.POST, "/api/v1/unidades", UNIDADE, ADMIN),
                new Caso(HttpMethod.PUT, "/api/v1/unidades/{unidade}", UNIDADE, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/salas", null, TODOS),
                new Caso(HttpMethod.GET, "/api/v1/salas/{sala}", null, TODOS),
                new Caso(HttpMethod.POST, "/api/v1/salas", SALA, ADMIN),
                new Caso(HttpMethod.PUT, "/api/v1/salas/{sala}", SALA, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/equipamentos", null, TODOS),
                new Caso(HttpMethod.GET, "/api/v1/equipamentos/{equipamento}", null, TODOS),
                new Caso(HttpMethod.POST, "/api/v1/equipamentos", EQUIPAMENTO, ADMIN),
                new Caso(HttpMethod.PUT, "/api/v1/equipamentos/{equipamento}", EQUIPAMENTO, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/usuarios", null, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/usuarios/{usuario}", null, ADMIN),
                new Caso(HttpMethod.POST, "/api/v1/usuarios", USUARIO, ADMIN),
                new Caso(HttpMethod.PUT, "/api/v1/usuarios/{usuario}", USUARIO_EDITAR, ADMIN),
                new Caso(HttpMethod.POST, "/api/v1/usuarios/{usuario}/totp/redefinir", null, ADMIN),
                new Caso(HttpMethod.POST, "/api/v1/usuarios/{usuario}/convite", null, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/perfis", null, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/auditoria/acessos", null, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/exportacao", null, EXPORTA_DADOS),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/pedidos-do-titular", null, LE_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/pedidos-do-titular", PEDIDO_DO_TITULAR,
                        EDITA_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/pedidos-do-titular/{pedido}/atendimento", null,
                        EDITA_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/pedidos-do-titular/{pedido}/recusa",
                        "{\"motivo\":\"Dado já conferido\"}", EDITA_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/lgpd/relatorio-dpo", null, ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/lgpd/arquivos-orfaos", null, ADMIN),
                // Sem confirmação o administrador recebe 422: passou pela autorização e nada é apagado.
                new Caso(HttpMethod.POST, "/api/v1/lgpd/arquivos-orfaos/remocao",
                        "{\"chaves\":[\"clinicas/x\"],\"confirmo\":false}", ADMIN),
                new Caso(HttpMethod.GET, "/api/v1/pacientes", null, LE_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}", null, LE_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/pacientes", PACIENTE, EDITA_PACIENTE),
                new Caso(HttpMethod.PUT, "/api/v1/pacientes/{paciente}", PACIENTE, EDITA_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/cep/{cep}", null, EDITA_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/agendamentos?inicio=2031-01-05T00:00:00Z&fim=2031-01-12T00:00:00Z",
                        null, LE_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/agendamentos/{agendamento}", null, LE_AGENDA),
                new Caso(HttpMethod.POST, "/api/v1/agendamentos", AGENDAMENTO, EDITA_AGENDA),
                new Caso(HttpMethod.PUT, "/api/v1/agendamentos/{agendamento}", ALTERAR_AGENDAMENTO, EDITA_AGENDA),
                new Caso(HttpMethod.POST, "/api/v1/agendamentos/{agendamento}/status", "{\"status\":\"CONFIRMADO\"}",
                        EDITA_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/agenda/recursos", null, LE_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/lista-espera", null, LE_AGENDA),
                new Caso(HttpMethod.POST, "/api/v1/lista-espera", ENTRADA_LISTA_ESPERA, EDITA_AGENDA),
                new Caso(HttpMethod.POST, "/api/v1/lista-espera/{entrada}/remocao", null, EDITA_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/agendamentos/{agendamento}/candidatos", null, LE_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/historico-agenda", null, LE_AGENDA),
                new Caso(HttpMethod.GET, "/api/v1/procedimentos", null, LE_CATALOGO),
                new Caso(HttpMethod.POST, "/api/v1/procedimentos", PROCEDIMENTO, EDITA_CATALOGO),
                new Caso(HttpMethod.PUT, "/api/v1/procedimentos/{procedimento}", PROCEDIMENTO, EDITA_CATALOGO),
                new Caso(HttpMethod.GET, "/api/v1/produtos", null, LE_CATALOGO),
                new Caso(HttpMethod.POST, "/api/v1/produtos", PRODUTO, EDITA_CATALOGO),
                new Caso(HttpMethod.PUT, "/api/v1/produtos/{produto}", PRODUTO, EDITA_CATALOGO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/pacotes", null, LE_PACOTE),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/pacotes", VENDA_PACOTE, VENDE_PACOTE),
                new Caso(HttpMethod.POST, "/api/v1/pacotes/{pacote}/cancelamento", "{\"motivo\":\"Desistência\"}",
                        VENDE_PACOTE),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/produtos-aplicados", null,
                        REGISTRA_PROCEDIMENTO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/produtos-aplicados", PRODUTO_APLICADO,
                        REGISTRA_PROCEDIMENTO),
                new Caso(HttpMethod.GET, "/api/v1/modelos-termo", null, LE_MODELO),
                new Caso(HttpMethod.POST, "/api/v1/modelos-termo", MODELO_TERMO, EDITA_MODELO),
                new Caso(HttpMethod.PUT, "/api/v1/modelos-termo/{modelo}", MODELO_TERMO, EDITA_MODELO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/termos", null, LE_TERMO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/termos", ASSINATURA, ASSINA_TERMO),
                new Caso(HttpMethod.GET, "/api/v1/orcamentos", null, LE_ORCAMENTO),
                new Caso(HttpMethod.GET, "/api/v1/orcamentos/{orcamento}", null, LE_ORCAMENTO),
                new Caso(HttpMethod.GET, "/api/v1/orcamentos/{orcamento}/pdf", null, LE_ORCAMENTO),
                new Caso(HttpMethod.GET, "/api/v1/termos/{termo}/pdf", null, LE_TERMO),
                new Caso(HttpMethod.GET, "/api/v1/campanhas/regras", null, CRM),
                new Caso(HttpMethod.POST, "/api/v1/campanhas/regras", REGRA, CRM),
                new Caso(HttpMethod.PUT, "/api/v1/campanhas/regras/{regra}", REGRA, CRM),
                new Caso(HttpMethod.DELETE, "/api/v1/campanhas/regras/{regraexcluir}", null, CRM),
                new Caso(HttpMethod.GET, "/api/v1/campanhas/retornos", null, CRM),
                new Caso(HttpMethod.POST, "/api/v1/orcamentos", ORCAMENTO, EDITA_ORCAMENTO),
                new Caso(HttpMethod.PUT, "/api/v1/orcamentos/{orcamento}", ORCAMENTO, EDITA_ORCAMENTO),
                new Caso(HttpMethod.DELETE, "/api/v1/orcamentos/{orcamentoexcluir}", null, EDITA_ORCAMENTO),
                new Caso(HttpMethod.POST, "/api/v1/orcamentos/{orcamento}/envio", null, EDITA_ORCAMENTO),
                new Caso(HttpMethod.POST, "/api/v1/orcamentos/{orcamento}/aprovacao", "{\"gerarPacotes\":false}",
                        DECIDE_FINANCEIRO),
                new Caso(HttpMethod.POST, "/api/v1/orcamentos/{orcamento}/recusa", null, DECIDE_FINANCEIRO),
                new Caso(HttpMethod.GET, "/api/v1/financeiro/pacientes", null, EDITA_ORCAMENTO),
                new Caso(HttpMethod.GET, "/api/v1/financeiro/profissionais", null, COBRANCA),
                new Caso(HttpMethod.GET, "/api/v1/cobrancas", null, LE_COBRANCA),
                new Caso(HttpMethod.GET, "/api/v1/cobrancas/{cobranca}", null, LE_COBRANCA),
                new Caso(HttpMethod.POST, "/api/v1/cobrancas", COBRANCA_NOVA, COBRANCA),
                new Caso(HttpMethod.POST, "/api/v1/cobrancas/{cobranca}/cancelamento", null, DECIDE_FINANCEIRO),
                new Caso(HttpMethod.GET, "/api/v1/relatorios/faturamento", null, LE_FINANCEIRO),
                new Caso(HttpMethod.GET, "/api/v1/relatorios/repasse", null, LE_FINANCEIRO),
                new Caso(HttpMethod.GET, "/api/v1/relatorios/receita-por-procedimento", null, LE_FINANCEIRO),
                new Caso(HttpMethod.PUT, "/api/v1/profissionais/{profissional}/percentual-repasse",
                        "{\"percentual\":40}", DECIDE_FINANCEIRO),
                // Os cinco perfis entram; o que cada um enxerga dentro do painel é conferido no PainelIT.
                new Caso(HttpMethod.GET, "/api/v1/painel", null, TODOS),
                new Caso(HttpMethod.GET, "/api/v1/leads", null, CRM),
                new Caso(HttpMethod.GET, "/api/v1/leads/{lead}", null, CRM),
                new Caso(HttpMethod.POST, "/api/v1/leads", LEAD, CRM),
                new Caso(HttpMethod.PUT, "/api/v1/leads/{lead}", LEAD, CRM),
                new Caso(HttpMethod.POST, "/api/v1/leads/{lead}/status", "{\"status\":\"AVALIACAO_AGENDADA\"}", CRM),
                new Caso(HttpMethod.POST, "/api/v1/leads/{lead}/conversao",
                        "{\"dataNascimento\":\"1990-01-01\",\"sexo\":\"FEMININO\"}", CRM_COM_PACIENTE),
                // Lead já convertido: o perfil permitido chega à regra (422) sem apagar nada entre as chamadas.
                new Caso(HttpMethod.DELETE, "/api/v1/leads/{convertido}", null, CRM),
                new Caso(HttpMethod.GET, "/api/v1/aniversariantes", null, CRM_COM_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/nps", null, CRM_COM_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/nps", "{\"pacienteId\":\"{paciente}\",\"nota\":9}",
                        CRM_COM_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/mensagens", null, CRM_COM_PACIENTE),
                new Caso(HttpMethod.POST, "/api/v1/mensagens/{mensagem}/resposta-simulada",
                        "{\"resposta\":\"CONFIRMOU\"}", CRM_COM_PACIENTE),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/prontuario", null, LE_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/prontuario/evolucoes-resumo", null,
                        EDITA_PRONTUARIO),
                new Caso(HttpMethod.PUT, "/api/v1/pacientes/{paciente}/anamnese", "{\"campos\":{}}",
                        EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/evolucoes", "{\"queixa\":\"x\"}",
                        EDITA_PRONTUARIO),
                new Caso(HttpMethod.PUT, "/api/v1/evolucoes/{evolucao}", "{\"versao\":0,\"queixa\":\"y\"}",
                        EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/evolucoes/{evolucao}/assinatura", null, EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/evolucoes/{evolucao}/invalidacao", "{\"motivo\":\"teste\"}",
                        EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/lesoes",
                        "{\"vista\":\"FRENTE\",\"x\":10,\"y\":10,\"regiao\":\"Face\"}", EDITA_PRONTUARIO),
                new Caso(HttpMethod.PUT, "/api/v1/lesoes/{lesao}",
                        "{\"versao\":0,\"regiao\":\"Face\",\"situacao\":\"RESOLVIDA\"}", EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/lesoes/{lesao}/fotos", null, LE_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/lesoes/{lesao}/fotos", FOTO, LE_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/receitas", null, EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/receitas", RECEITA, EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/receitas/{receita}/pdf", null, EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/atestados", null, EDITA_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/atestados", ATESTADO, EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/atestados/{atestado}/pdf", null, EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/pacientes/{paciente}/laudos", null, LE_PRONTUARIO),
                new Caso(HttpMethod.POST, "/api/v1/pacientes/{paciente}/laudos", LAUDO, EDITA_PRONTUARIO),
                new Caso(HttpMethod.GET, "/api/v1/laudos/{laudo}/url", null, LE_PRONTUARIO));
    }

    /** Endpoints abertos de propósito (sem token). */
    static final Set<String> PUBLICOS = Set.of("GET /api/v1/sistema/info", "POST /api/v1/auth/login",
            "POST /api/v1/auth/totp", "POST /api/v1/auth/refresh", "POST /api/v1/auth/logout",
            "POST /api/v1/auth/senha/esqueci", "POST /api/v1/auth/senha/redefinir",
            "POST /api/v1/webhooks/pagamentos");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    br.com.dermacrm.financeiro.FinanceiroDeTeste financeiro;

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mapeamentos;

    ClinicaDeTeste clinica;
    String receitaId;
    String atestadoId;
    String laudoId;
    String pedidoId;
    String termoId;
    String regraId;
    String regraExcluirId;

    @BeforeAll
    void preparar() throws Exception {
        clinica = cenario.novaClinica();
        FIN = financeiro.criar(clinica);
        String base = "/api/v1/pacientes/" + clinica.pacienteId();
        receitaId = criar(base + "/receitas", RECEITA);
        atestadoId = criar(base + "/atestados", ATESTADO);
        pedidoId = criar(base + "/pedidos-do-titular", PEDIDO_DO_TITULAR);
        termoId = criar(base + "/termos", ASSINATURA.replace("{modelo}", clinica.modeloTermoId().toString()));
        regraId = criar("/api/v1/campanhas/regras", REGRA.replace("{procedimento}", clinica.procedimentoId()
                .toString()));
        regraExcluirId = criar("/api/v1/campanhas/regras", REGRA.replace("{procedimento}", clinica
                .procedimentoId().toString()));
        laudoId = com.jayway.jsonpath.JsonPath.read(mvc.post().uri(base + "/laudos").multipart().file(
                new org.springframework.mock.web.MockMultipartFile("arquivo", "l.pdf", "application/pdf",
                        "%PDF-1.4 teste\n%%EOF".getBytes()))
                .file(new org.springframework.mock.web.MockMultipartFile(
                        "titulo", null, "text/plain", "Laudo de teste".getBytes()))
                .header("Authorization", "Bearer " + clinica.token(
                        DERMATOLOGISTA))
                .exchange().getResponse().getContentAsString(), "$.id");
    }

    private String criar(String uri, String corpo) throws Exception {
        return com.jayway.jsonpath.JsonPath.read(mvc.post().uri(uri).header("Authorization", "Bearer " + clinica
                .token(DERMATOLOGISTA)).contentType(MediaType.APPLICATION_JSON).content(corpo).exchange()
                .getResponse().getContentAsString(), "$.id");
    }

    private String uri(Caso c) {
        return c.uri(clinica).replace("{receita}", receitaId).replace("{atestado}", atestadoId).replace("{laudo}",
                laudoId).replace("{pedido}", pedidoId).replace("{termo}", termoId)
                .replace("{regraexcluir}", regraExcluirId).replace("{regra}", regraId);
    }

    static Stream<Arguments> perfilPorCaso() {
        List<Arguments> lista = new ArrayList<>();
        for (Caso c : casos()) {
            for (Perfil p : Perfil.values()) {
                lista.add(Arguments.of(c, p));
            }
        }
        return lista.stream();
    }

    @ParameterizedTest(name = "{1} em {0}")
    @MethodSource("perfilPorCaso")
    void cadaPerfilSoFazOQuePode(Caso c, Perfil perfil) {
        int status = chamar(c, clinica.token(perfil));
        if (c.permitidos().contains(perfil)) {
            // Permitido: passa pela autorização (pode haver 4xx de regra, como reenviar convite de quem já
            // entrou).
            assertThat(status).as("%s deveria poder %s", perfil, c.padrao()).isNotIn(401, 403, 404).isLessThan(500);
        } else {
            assertThat(status).as("%s não deveria poder %s", perfil, c.padrao()).isEqualTo(403);
        }
    }

    @Test
    void semTokenTudoDevolve401() {
        for (Caso c : casos()) {
            assertThat(chamar(c, null)).as(c.padrao()).isEqualTo(401);
        }
    }

    @Test
    void tokenAdulteradoDevolve401() {
        String adulterado = clinica.token(ADMINISTRADOR).substring(0, 40) + "x" + clinica.token(ADMINISTRADOR)
                .substring(41);
        assertThat(chamar(casos().get(1), adulterado)).isEqualTo(401);
    }

    @Test
    void todoEndpointDaApiEstaNaMatriz() {
        Set<String> naMatriz = new java.util.HashSet<>();
        casos().forEach(c -> naMatriz.add(c.padrao()));
        List<String> faltando = mapeamentos.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream().flatMap(p -> info.getMethodsCondition()
                        .getMethods().stream().map(m -> m.name() + " " + p.replaceAll("\\{[a-zA-Z]+\\}", "{id}"))))
                .filter(e -> e.contains(" /api/"))
                .filter(e -> !PUBLICOS.contains(e))
                .filter(e -> !naMatriz.contains(e))
                .sorted()
                .toList();
        assertThat(faltando).as("Endpoints sem linha na matriz de permissões").isEmpty();
    }

    private int chamar(Caso c, String token) {
        if (c.corpo() == LAUDO) {
            var laudo = mvc.post().uri(uri(c)).multipart().file(new org.springframework.mock.web.MockMultipartFile(
                    "arquivo", "l.pdf", "application/pdf", "%PDF-1.4 teste\n%%EOF".getBytes()))
                    .file(new org.springframework.mock.web.MockMultipartFile("titulo", null, "text/plain",
                            "Laudo".getBytes()));
            if (token != null) {
                laudo = laudo.header("Authorization", "Bearer " + token);
            }
            return laudo.exchange().getResponse().getStatus();
        }
        if (c.corpo() == FOTO) {
            var foto = mvc.post().uri(c.uri(clinica)).multipart()
                    .file(new org.springframework.mock.web.MockMultipartFile(
                            "arquivo", "f.jpg", "image/jpeg", br.com.dermacrm.prontuario.ImagensDeTeste.jpeg(16, 16)))
                    .param(
                            "tipo", "CLINICA");
            if (token != null) {
                foto = foto.header("Authorization", "Bearer " + token);
            }
            return foto.exchange().getResponse().getStatus();
        }
        String corpo = c.corpo() == null
                ? null
                : c.corpo().contains("%s")
                        ? c.corpo().formatted(valorDoCorpo(c))
                        : c
                                .corpo();
        if (corpo != null) {
            corpo = c.preencher(corpo, clinica);
        }
        var req = mvc.method(c.metodo()).uri(uri(c));
        if (token != null) {
            req = req.header("Authorization", "Bearer " + token);
        }
        if (corpo != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return req.exchange().getResponse().getStatus();
    }

    private String valorDoCorpo(Caso c) {
        if (c.corpo().contains("unidadeId")) {
            return clinica.unidadeId().toString();
        }
        if (c.corpo() == USUARIO_EDITAR) {
            return clinica.alvo().email();
        }
        return java.util.UUID.randomUUID().toString().substring(0, 8);
    }
}
