package br.com.dermacrm;

import br.com.dermacrm.administracao.domain.Clinica;
import br.com.dermacrm.administracao.domain.Endereco;
import br.com.dermacrm.administracao.domain.Equipamento;
import br.com.dermacrm.administracao.domain.Sala;
import br.com.dermacrm.administracao.domain.TipoEquipamento;
import br.com.dermacrm.administracao.domain.TipoSala;
import br.com.dermacrm.administracao.domain.Unidade;
import br.com.dermacrm.administracao.domain.Usuario;
import br.com.dermacrm.administracao.repository.ClinicaRepository;
import br.com.dermacrm.administracao.repository.EquipamentoRepository;
import br.com.dermacrm.administracao.repository.SalaRepository;
import br.com.dermacrm.administracao.repository.UnidadeRepository;
import br.com.dermacrm.administracao.repository.UsuarioRepository;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.ListaEspera;
import br.com.dermacrm.agenda.domain.PeriodoPreferido;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.agenda.repository.ListaEsperaRepository;
import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.seguranca.EmissorDeToken;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import br.com.dermacrm.pacientes.domain.Paciente;
import br.com.dermacrm.pacientes.domain.Sexo;
import br.com.dermacrm.pacientes.repository.PacienteRepository;
import br.com.dermacrm.procedimentos.domain.CategoriaProcedimento;
import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import br.com.dermacrm.procedimentos.domain.Pacote;
import br.com.dermacrm.procedimentos.domain.Procedimento;
import br.com.dermacrm.procedimentos.domain.Produto;
import br.com.dermacrm.procedimentos.repository.ModeloTermoRepository;
import br.com.dermacrm.procedimentos.repository.PacoteRepository;
import br.com.dermacrm.procedimentos.repository.ProcedimentoRepository;
import br.com.dermacrm.procedimentos.repository.ProdutoRepository;
import br.com.dermacrm.prontuario.domain.Evolucao;
import br.com.dermacrm.prontuario.domain.Lesao;
import br.com.dermacrm.prontuario.domain.Vista;
import br.com.dermacrm.prontuario.repository.EvolucaoRepository;
import br.com.dermacrm.prontuario.repository.LesaoRepository;
import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.OrigemLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Monta dados fictícios para os testes: cada chamada cria uma clínica nova (isolada das outras) com
 * uma unidade, uma sala e um usuário por perfil.
 */
@TestComponent
public class Cenario {

    public static final String SENHA = "SenhaDeTeste123";
    public static final String SEGREDO_TOTP = "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP";

    public record Usuarios(UUID id, String email, String token) {
    }

    public record ClinicaDeTeste(UUID id, UUID unidadeId, UUID salaId, UUID equipamentoId, UUID pacienteId,
            UUID agendamentoId, UUID lesaoId, UUID evolucaoId, UUID listaEsperaId, UUID outroPacienteId,
            UUID procedimentoId, UUID produtoId, UUID pacoteId, UUID modeloTermoId, UUID leadId,
            UUID leadConvertidoId, UUID mensagemId, Usuarios alvo,
            Map<Perfil, Usuarios> usuarios) {
        public String token(Perfil p) {
            return usuarios.get(p).token();
        }

        public Usuarios usuario(Perfil p) {
            return usuarios.get(p);
        }
    }

    private final OperacaoDeSistema sistema;
    private final ClinicaRepository clinicas;
    private final UnidadeRepository unidades;
    private final SalaRepository salas;
    private final UsuarioRepository usuarios;
    private final EquipamentoRepository equipamentos;
    private final PacienteRepository pacientes;
    private final AgendamentoRepository agendamentos;
    private final ListaEsperaRepository listaEspera;
    private final LesaoRepository lesoes;
    private final EvolucaoRepository evolucoes;
    private final ProcedimentoRepository procedimentos;
    private final ProdutoRepository produtos;
    private final PacoteRepository pacotes;
    private final ModeloTermoRepository modelosTermo;
    private final LeadRepository leads;
    private final MensagemRepository mensagens;
    private final EmissorDeToken emissor;
    private final PasswordEncoder senhas;
    private final Cifrador cifrador;

    Cenario(OperacaoDeSistema sistema, ClinicaRepository clinicas, UnidadeRepository unidades, SalaRepository salas,
            UsuarioRepository usuarios, EquipamentoRepository equipamentos, PacienteRepository pacientes,
            AgendamentoRepository agendamentos, ListaEsperaRepository listaEspera, LesaoRepository lesoes,
            EvolucaoRepository evolucoes, ProcedimentoRepository procedimentos, ProdutoRepository produtos,
            PacoteRepository pacotes, ModeloTermoRepository modelosTermo, LeadRepository leads,
            MensagemRepository mensagens,
            EmissorDeToken emissor,
            PasswordEncoder senhas, Cifrador cifrador) {
        this.sistema = sistema;
        this.clinicas = clinicas;
        this.unidades = unidades;
        this.salas = salas;
        this.usuarios = usuarios;
        this.equipamentos = equipamentos;
        this.pacientes = pacientes;
        this.agendamentos = agendamentos;
        this.listaEspera = listaEspera;
        this.lesoes = lesoes;
        this.evolucoes = evolucoes;
        this.procedimentos = procedimentos;
        this.produtos = produtos;
        this.pacotes = pacotes;
        this.modelosTermo = modelosTermo;
        this.leads = leads;
        this.mensagens = mensagens;
        this.emissor = emissor;
        this.senhas = senhas;
        this.cifrador = cifrador;
    }

    public ClinicaDeTeste novaClinica() {
        UUID clinicaId = sistema.comoSistema(() -> clinicas.save(new Clinica("Clínica de Teste " + curto())).getId());
        String hash = senhas.encode(SENHA);
        return sistema.comoClinica(clinicaId, () -> {
            Unidade u = new Unidade("Unidade " + curto(), null, new Endereco(null, null, null, null, null, null,
                    null));
            u.paraClinica(clinicaId);
            unidades.save(u);
            Sala s = new Sala(u.getId(), "Sala " + curto(), TipoSala.CONSULTORIO);
            s.paraClinica(clinicaId);
            salas.save(s);
            Equipamento e = new Equipamento(u.getId(), "Laser " + curto(), TipoEquipamento.LASER, null);
            e.paraClinica(clinicaId);
            equipamentos.save(e);
            Map<Perfil, Usuarios> mapa = new EnumMap<>(Perfil.class);
            for (Perfil p : Perfil.values()) {
                String email = p.name().toLowerCase() + "-" + curto() + "@teste.dermacrm.local";
                Usuario usuario = new Usuario("Usuário " + p.name(), email, Set.of(p), null);
                usuario.paraClinica(clinicaId);
                usuario.definirSenha(hash);
                if (p.exigeTotp()) {
                    usuario.prepararTotp(cifrador.cifrar(SEGREDO_TOTP));
                    usuario.ativarTotp();
                }
                usuarios.save(usuario);
                String token = emissor.emitir(usuario.getId(), clinicaId, email, Set.of(p)).valor();
                mapa.put(p, new Usuarios(usuario.getId(), email, token));
            }
            // Usuário só para ser alterado nos testes, sem token em uso.
            String emailAlvo = "alvo-" + curto() + "@teste.dermacrm.local";
            Usuario alvo = new Usuario("Usuário Alvo", emailAlvo, Set.of(Perfil.RECEPCAO), null);
            alvo.paraClinica(clinicaId);
            alvo.definirSenha(hash);
            usuarios.save(alvo);
            Paciente paciente = new Paciente(new Paciente.Dados("Paciente Fictício " + curto(), null,
                    java.time.LocalDate.of(1990, 5, 10), Sexo.FEMININO, "(61) 99999-0000", null, null, null, null, null,
                    null, null, null, null, null, null, null, null, true, false, true), null, null,
                    java.time.Instant
                            .now());
            paciente.paraClinica(clinicaId);
            pacientes.save(paciente);
            java.time.Instant ref = java.time.Instant.parse("2031-01-06T13:00:00Z");
            Agendamento ag = new Agendamento(paciente.getId(), mapa.get(Perfil.DERMATOLOGISTA).id(), s.getId(), null,
                    TipoAgendamento.CONSULTA, ref, ref.plusSeconds(1800), null);
            ag.paraClinica(clinicaId);
            agendamentos.save(ag);
            Lesao lesao = new Lesao(paciente.getId(), Vista.FRENTE, java.math.BigDecimal.valueOf(50),
                    java.math.BigDecimal
                            .valueOf(30),
                    "Tórax", "Nevo de teste");
            lesao.paraClinica(clinicaId);
            lesoes.save(lesao);
            Evolucao evolucao = new Evolucao(paciente.getId(), ag.getId(), mapa.get(Perfil.DERMATOLOGISTA).id(),
                    new Evolucao.Conteudo("Queixa de teste", null, "L70.0", "Acne vulgar", null, null));
            evolucao.paraClinica(clinicaId);
            evolucoes.save(evolucao);
            // Segundo paciente, sem agendamento: serve de histórico vazio e dono da entrada da lista de espera.
            Paciente outro = new Paciente(new Paciente.Dados("Outro Paciente Fictício " + curto(), null,
                    java.time.LocalDate.of(1985, 3, 2), Sexo.MASCULINO, "(61) 98888-0000", null, null, null, null, null,
                    null, null, null, null, null, null, null, null, true, false, true), null, null,
                    java.time.Instant
                            .now());
            outro.paraClinica(clinicaId);
            pacientes.save(outro);
            // Data distante: nenhum teste agenda tão longe, então a entrada segue ativa para quem a usa.
            ListaEspera espera = new ListaEspera(outro.getId(), mapa.get(Perfil.DERMATOLOGISTA).id(),
                    PeriodoPreferido.QUALQUER, java.time.LocalDate.of(2040, 1, 1), null);
            espera.paraClinica(clinicaId);
            listaEspera.save(espera);
            // Catálogo, produto, pacote de 2 sessões do paciente principal e um modelo de termo.
            Procedimento proc = new Procedimento(new Procedimento.Dados("Peeling " + curto(),
                    CategoriaProcedimento.ESTETICO, 40, java.math.BigDecimal.valueOf(400), 30, true));
            proc.paraClinica(clinicaId);
            procedimentos.save(proc);
            Produto produto = new Produto(new Produto.Dados("Ácido " + curto(), "Fabricante", "mL", true));
            produto.paraClinica(clinicaId);
            produtos.save(produto);
            Pacote pacote = new Pacote(paciente.getId(), proc.getId(), 2, java.math.BigDecimal.valueOf(700),
                    java.time.LocalDate.of(2035, 12, 31));
            pacote.paraClinica(clinicaId);
            pacotes.save(pacote);
            ModeloTermo modelo = new ModeloTermo("Termo " + curto(), "Texto do termo de teste.");
            modelo.paraClinica(clinicaId);
            modelosTermo.save(modelo);
            // CRM: um lead aberto, um já convertido (não pode ser excluído) e a confirmação enviada do
            // agendamento.
            Lead lead = new Lead("Lead Fictício " + curto(), "(61) 97777-0000", null, OrigemLead.INSTAGRAM, "Peeling");
            lead.paraClinica(clinicaId);
            leads.save(lead);
            Lead convertido = new Lead("Lead Convertido " + curto(), "(61) 97777-1111", null, OrigemLead.SITE, null);
            convertido.paraClinica(clinicaId);
            convertido.converter(outro.getId());
            leads.save(convertido);
            MensagemEnviada mensagem = new MensagemEnviada(MensagemEnviada.Canal.WHATSAPP,
                    MensagemEnviada.Tipo.CONFIRMACAO, "(**) *****-0000", "Olá! Seu atendimento foi agendado.",
                    paciente.getId(), ag.getId(), 1, null);
            mensagem.paraClinica(clinicaId);
            mensagens.save(mensagem);
            return new ClinicaDeTeste(clinicaId, u.getId(), s.getId(), e.getId(), paciente.getId(), ag.getId(),
                    lesao.getId(), evolucao.getId(), espera.getId(), outro.getId(),
                    proc.getId(), produto.getId(), pacote.getId(), modelo.getId(), lead.getId(),
                    convertido.getId(), mensagem.getId(),
                    new Usuarios(alvo.getId(), emailAlvo,
                            null),
                    mapa);
        });
    }

    private static String curto() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
