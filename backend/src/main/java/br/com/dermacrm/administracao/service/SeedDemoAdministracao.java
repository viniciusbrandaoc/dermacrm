package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.domain.Clinica;
import br.com.dermacrm.administracao.domain.DadosProfissionais;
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
import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seed da demonstração (perfil demo): dados 100% fictícios. Idempotente: se a clínica da demo já
 * existe, não faz nada. Credenciais documentadas no README.
 */
@Component
@Profile("demo")
@Order(10)
class SeedDemoAdministracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoAdministracao.class);

    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");
    static final UUID CLINICA_OUTRA = UUID.fromString("00000000-0000-4000-8000-000000000002");
    /** Senha pública da demo local (README). Em prod a API exige outra, via DEMO_SENHA. */
    static final String SENHA_PADRAO = "DermaDemo2026";
    /** Segredo TOTP só da demo, para cadastrar no app autenticador (README). */
    static final String TOTP_DEMO = "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP";

    /** Conta de avaliação com os cinco perfis, só no perfil demo (README). */
    static final String AVALIADOR = "avaliador@demo.dermacrm.local";

    private final OperacaoDeSistema sistema;
    private final ClinicaRepository clinicas;
    private final UnidadeRepository unidades;
    private final SalaRepository salas;
    private final EquipamentoRepository equipamentos;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final Cifrador cifrador;
    private final String senhaDemo;

    SeedDemoAdministracao(OperacaoDeSistema sistema, ClinicaRepository clinicas, UnidadeRepository unidades,
            SalaRepository salas, EquipamentoRepository equipamentos, UsuarioRepository usuarios,
            PasswordEncoder senhas, Cifrador cifrador,
            @org.springframework.beans.factory.annotation.Value("${dermacrm.demo-senha:" + SENHA_PADRAO
                    + "}") String senhaDemo,
            org.springframework.core.env.Environment ambiente) {
        if (ambiente.acceptsProfiles(org.springframework.core.env.Profiles.of("prod")) && (senhaDemo == null
                || senhaDemo.isBlank() || SENHA_PADRAO.equals(senhaDemo))) {
            throw new IllegalStateException("Em prod a senha da demo não pode ser a padrão: defina DEMO_SENHA");
        }
        this.senhaDemo = senhaDemo;
        this.sistema = sistema;
        this.clinicas = clinicas;
        this.unidades = unidades;
        this.salas = salas;
        this.equipamentos = equipamentos;
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.cifrador = cifrador;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (sistema.comoSistema(() -> clinicas.existsById(CLINICA_DEMO))) {
            garantirAvaliador();
            return;
        }
        String hash = senhas.encode(senhaDemo);
        sistema.comoSistema(() -> {
            Clinica c = clinicas.save(comId(new Clinica("Clínica Demonstração Pele & Cuidado"), CLINICA_DEMO));
            c.atualizar(c.getNome(), "00000000000191", "6130000000", "contato@demo.dermacrm.local",
                    "Encarregado Fictício", "dpo@demo.dermacrm.local");
            return null;
        });
        sistema.comoClinica(CLINICA_DEMO, () -> {
            Unidade asaSul = unidade("Unidade Asa Sul", "70390000", "Brasília");
            Unidade aguasClaras = unidade("Unidade Águas Claras", "71900000", "Brasília");
            sala(asaSul, "Consultório 1", TipoSala.CONSULTORIO);
            sala(asaSul, "Consultório 2", TipoSala.CONSULTORIO);
            sala(asaSul, "Sala de Procedimentos", TipoSala.PROCEDIMENTO);
            sala(aguasClaras, "Consultório 1", TipoSala.CONSULTORIO);
            sala(aguasClaras, "Sala de Laser", TipoSala.PROCEDIMENTO);
            Equipamento laser = new Equipamento(aguasClaras.getId(), "Laser Fracionado CO2", TipoEquipamento.LASER,
                    "DEMO-LASER-001");
            laser.paraClinica(CLINICA_DEMO);
            equipamentos.save(laser);
            Equipamento dermatoscopio = new Equipamento(asaSul.getId(), "Dermatoscópio Digital",
                    TipoEquipamento.DERMATOSCOPIO, "DEMO-DERM-001");
            dermatoscopio.paraClinica(CLINICA_DEMO);
            equipamentos.save(dermatoscopio);

            usuario("Ana Administradora", "admin@demo.dermacrm.local", Perfil.ADMINISTRADOR, null, hash, true);
            usuario("Dra. Helena Duarte", "helena@demo.dermacrm.local", Perfil.DERMATOLOGISTA,
                    new DadosProfissionais("000001", "DF", "00001", "Dermatologia"), hash, true);
            usuario("Dr. Rafael Moura", "rafael@demo.dermacrm.local", Perfil.DERMATOLOGISTA,
                    new DadosProfissionais("000002", "DF", "00002", "Dermatologia"), hash, true);
            usuario("Enf. Carla Nunes", "enfermagem@demo.dermacrm.local", Perfil.ENFERMAGEM,
                    new DadosProfissionais(null, null, null, "Enfermagem estética"), hash, false);
            usuario("Bruno Recepção", "recepcao@demo.dermacrm.local", Perfil.RECEPCAO, null, hash, false);
            usuario("Fernanda Financeiro", "financeiro@demo.dermacrm.local", Perfil.FINANCEIRO, null, hash, false);
            return null;
        });
        // Segunda clínica, só para demonstrar que uma clínica nunca vê dado da outra.
        sistema.comoSistema(() -> clinicas.save(comId(new Clinica("Clínica Exemplo Vizinha"), CLINICA_OUTRA)));
        sistema.comoClinica(CLINICA_OUTRA, () -> {
            unidade("Unidade Centro", "01000000", "São Paulo");
            usuario("Otávio Admin Vizinho", "admin@vizinha.dermacrm.local", Perfil.ADMINISTRADOR, null, hash, true);
            return null;
        });
        garantirAvaliador();
        log.info("Seed de demonstração da administração criado");
    }

    /**
     * Conta de avaliação só da demo: acumula os cinco perfis para testar tudo com um login, sem dar ao
     * perfil Administrador permissões clínicas ou de cobrança. Idempotente, inclusive em banco já semeado.
     */
    private void garantirAvaliador() {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            if (usuarios.findByEmailIgnoreCase(AVALIADOR).isEmpty()) {
                usuario("Avaliador da Demo", AVALIADOR, EnumSet.allOf(Perfil.class),
                        new DadosProfissionais("000003", "DF", "00003", "Dermatologia"), senhas.encode(senhaDemo),
                        true);
                log.info("Conta de avaliação da demo criada");
            }
            return null;
        });
    }

    private Unidade unidade(String nome, String cep, String cidade) {
        Unidade u = new Unidade(nome, "6130000000", new Endereco(cep, "Endereço fictício", "100", null, "Centro",
                cidade, "DF"));
        u.paraClinica(clinicaAtual());
        return unidades.save(u);
    }

    private void sala(Unidade unidade, String nome, TipoSala tipo) {
        Sala s = new Sala(unidade.getId(), nome, tipo);
        s.paraClinica(unidade.getClinicaId());
        salas.save(s);
    }

    private void usuario(String nome, String email, Perfil perfil, DadosProfissionais dados, String hash,
            boolean totp) {
        usuario(nome, email, Set.of(perfil), dados, hash, totp);
    }

    private void usuario(String nome, String email, Set<Perfil> perfis, DadosProfissionais dados, String hash,
            boolean totp) {
        Usuario u = new Usuario(nome, email, perfis, dados);
        u.paraClinica(clinicaAtual());
        u.definirSenha(hash);
        if (totp) {
            u.prepararTotp(cifrador.cifrar(TOTP_DEMO));
            u.ativarTotp();
        }
        usuarios.save(u);
    }

    private static UUID clinicaAtual() {
        return br.com.dermacrm.compartilhado.seguranca.ContextoDeTenant.atual();
    }

    private static Clinica comId(Clinica c, UUID id) {
        c.definirIdParaSeed(id);
        return c;
    }
}
