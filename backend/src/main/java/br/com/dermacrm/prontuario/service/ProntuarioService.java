package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.pacientes.PacientesApi.DadosClinicos;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import br.com.dermacrm.prontuario.domain.Anamnese;
import br.com.dermacrm.prontuario.domain.CamposDaAnamnese;
import br.com.dermacrm.prontuario.domain.Evolucao;
import br.com.dermacrm.prontuario.domain.FotoClinica;
import br.com.dermacrm.prontuario.domain.Lesao;
import br.com.dermacrm.prontuario.domain.RegraDoProntuario;
import br.com.dermacrm.prontuario.domain.SituacaoLesao;
import br.com.dermacrm.prontuario.domain.StatusEvolucao;
import br.com.dermacrm.prontuario.domain.TipoFoto;
import br.com.dermacrm.prontuario.domain.Vista;
import br.com.dermacrm.prontuario.repository.AnamneseRepository;
import br.com.dermacrm.prontuario.repository.EvolucaoRepository;
import br.com.dermacrm.prontuario.repository.FotoClinicaRepository;
import br.com.dermacrm.prontuario.repository.LesaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Prontuário dermatológico. Toda leitura e alteração grava log_acesso (regra 1). Quem tem só a
 * leitura limitada (enfermagem) vê identificação, alergias, lesões e fotos, mas não a anamnese nem as
 * evoluções. Nada é apagado: evolução é invalidada com motivo, lesão vira resolvida.
 */
@Service
@Transactional
public class ProntuarioService {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final PacientesApi pacientes;
    private final AgendaApi agenda;
    private final AnamneseRepository anamneses;
    private final EvolucaoRepository evolucoes;
    private final LesaoRepository lesoes;
    private final FotoClinicaRepository fotos;
    private final ArmazenamentoDeArquivos arquivos;
    private final RegistroDeAcesso acessos;
    private final JsonMapper json;

    ProntuarioService(PacientesApi pacientes, AgendaApi agenda, AnamneseRepository anamneses,
            EvolucaoRepository evolucoes, LesaoRepository lesoes, FotoClinicaRepository fotos,
            ArmazenamentoDeArquivos arquivos, RegistroDeAcesso acessos, JsonMapper json) {
        this.pacientes = pacientes;
        this.agenda = agenda;
        this.anamneses = anamneses;
        this.evolucoes = evolucoes;
        this.lesoes = lesoes;
        this.fotos = fotos;
        this.arquivos = arquivos;
        this.acessos = acessos;
        this.json = json;
    }

    /** {@code semTexto} esconde a descrição da lesão na leitura limitada. */
    public record LesaoComFotos(Lesao lesao, long quantidadeDeFotos, LocalDate ultimaFoto, boolean semTexto) {
        public LesaoComFotos(Lesao lesao, long quantidadeDeFotos, LocalDate ultimaFoto) {
            this(lesao, quantidadeDeFotos, ultimaFoto, false);
        }
    }

    /** Anamnese e evoluções vêm nulas quando o acesso é limitado. */
    public record Prontuario(DadosClinicos paciente, boolean limitado, CamposDaAnamnese anamnese, Long versaoAnamnese,
            List<Evolucao> evolucoes, List<LesaoComFotos> lesoes) {
    }

    /** {@code semTexto} esconde a observação da foto na leitura limitada. */
    public record FotoComUrl(FotoClinica foto, String url, String urlMiniatura, boolean semTexto) {
    }

    @Transactional(readOnly = true)
    public Prontuario abrir(UUID pacienteId) {
        DadosClinicos paciente = paciente(pacienteId);
        boolean limitado = !UsuarioAtual.obrigatorio().permissoes().contains(Permissao.PRONTUARIO_LER);
        acessos.registrar("prontuario", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        Map<UUID, List<FotoClinica>> porLesao = fotos.findByPacienteId(pacienteId).stream().collect(Collectors
                .groupingBy(FotoClinica::getLesaoId));
        List<LesaoComFotos> marcadas = lesoes.findByPacienteIdOrderByCriadoEm(pacienteId).stream().map(l -> {
            List<FotoClinica> dela = porLesao.getOrDefault(l.getId(), List.of());
            LocalDate ultima = dela.stream().map(FotoClinica::getTiradaEm).max(LocalDate::compareTo).orElse(null);
            return new LesaoComFotos(l, dela.size(), ultima);
        }).toList();
        if (limitado) {
            // Leitura limitada: região, situação e fotos, sem o texto livre do médico (ADR 008).
            return new Prontuario(paciente, true, null, null, null, marcadas.stream().map(m -> new LesaoComFotos(m
                    .lesao(), m.quantidadeDeFotos(), m.ultimaFoto(), true)).toList());
        }
        var anamnese = anamneses.findByPacienteId(pacienteId);
        return new Prontuario(paciente, false, anamnese.map(a -> ler(a.getDados())).orElse(CamposDaAnamnese
                .vazia()), anamnese.map(Anamnese::getVersao).orElse(null), evolucoes
                        .findByPacienteIdOrderByCriadoEmDesc(pacienteId),
                marcadas);
    }

    /** Evoluções assinadas do paciente, para a linha do tempo. Leitura de dado clínico: grava o acesso. */
    @Transactional(readOnly = true)
    public List<Evolucao> evolucoesAssinadas(UUID pacienteId) {
        paciente(pacienteId);
        acessos.registrar("evolucao", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        return evolucoes.findByPacienteIdAndStatusOrderByAssinadaEmDesc(pacienteId, StatusEvolucao.ASSINADA);
    }

    public record AnamneseSalva(CamposDaAnamnese campos, Long versao) {
    }

    public AnamneseSalva salvarAnamnese(UUID pacienteId, Long versao, CamposDaAnamnese campos) {
        paciente(pacienteId);
        var existente = anamneses.findByPacienteId(pacienteId);
        Anamnese a;
        if (existente.isPresent()) {
            a = existente.get();
            exigirVersao(a.getVersao(), versao, "A anamnese");
            a.atualizar(escrever(campos));
            a = anamneses.saveAndFlush(a);
            acessos.registrar("anamnese", a.getId(), pacienteId, AcaoDeAcesso.ALTERACAO);
        } else {
            a = anamneses.saveAndFlush(new Anamnese(pacienteId, escrever(campos)));
            acessos.registrar("anamnese", a.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        }
        return new AnamneseSalva(ler(a.getDados()), a.getVersao());
    }

    /** Metadados das fotos, sem URL (para contagem após alterar a lesão). */
    @Transactional(readOnly = true)
    public List<FotoClinica> fotosSemUrl(UUID lesaoId) {
        return fotos.findByLesaoIdOrderByTiradaEmAscCriadoEmAsc(lesaoId);
    }

    public Evolucao registrarEvolucao(UUID pacienteId, UUID agendamentoId, Evolucao.Conteudo conteudo) {
        paciente(pacienteId);
        if (agendamentoId != null && !agenda.agendamentoDoPaciente(agendamentoId, pacienteId)) {
            throw new Erros.RegraViolada("agendamento-invalido", "O agendamento não é deste paciente.");
        }
        Evolucao e = regra(() -> new Evolucao(pacienteId, agendamentoId, UsuarioAtual.obrigatorio().id(),
                conteudo));
        evolucoes.save(e);
        acessos.registrar("evolucao", e.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        return e;
    }

    public Evolucao alterarEvolucao(UUID id, Long versao, Evolucao.Conteudo conteudo) {
        Evolucao e = evolucao(id);
        exigirVersao(e.getVersao(), versao, "A evolução");
        regra(() -> {
            e.alterar(UsuarioAtual.obrigatorio().id(), conteudo);
            return e;
        });
        acessos.registrar("evolucao", id, e.getPacienteId(), AcaoDeAcesso.ALTERACAO);
        return evolucoes.saveAndFlush(e);
    }

    public Evolucao assinarEvolucao(UUID id) {
        Evolucao e = evolucao(id);
        regra(() -> {
            e.assinar(UsuarioAtual.obrigatorio().id());
            return e;
        });
        acessos.registrar("evolucao", id, e.getPacienteId(), AcaoDeAcesso.ALTERACAO);
        return evolucoes.saveAndFlush(e);
    }

    public Evolucao invalidarEvolucao(UUID id, String motivo) {
        Evolucao e = evolucao(id);
        regra(() -> {
            e.invalidar(UsuarioAtual.obrigatorio().id(), motivo);
            return e;
        });
        acessos.registrar("evolucao", id, e.getPacienteId(), AcaoDeAcesso.ALTERACAO);
        return evolucoes.saveAndFlush(e);
    }

    public Lesao marcarLesao(UUID pacienteId, Vista vista, BigDecimal x, BigDecimal y, String regiao,
            String descricao) {
        paciente(pacienteId);
        Lesao l = regra(() -> new Lesao(pacienteId, vista, x, y, regiao.strip(), vazioParaNulo(descricao)));
        lesoes.save(l);
        acessos.registrar("lesao", l.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        return l;
    }

    public Lesao alterarLesao(UUID id, Long versao, String regiao, String descricao, SituacaoLesao situacao) {
        Lesao l = lesao(id);
        exigirVersao(l.getVersao(), versao, "A lesão");
        l.alterar(regiao.strip(), vazioParaNulo(descricao), situacao);
        acessos.registrar("lesao", id, l.getPacienteId(), AcaoDeAcesso.ALTERACAO);
        return lesoes.saveAndFlush(l);
    }

    /** Fotos da lesão em ordem de data, cada uma com URL assinada de 5 minutos. */
    @Transactional(readOnly = true)
    public List<FotoComUrl> fotos(UUID lesaoId) {
        Lesao l = lesao(lesaoId);
        acessos.registrar("foto", lesaoId, l.getPacienteId(), AcaoDeAcesso.LEITURA);
        boolean limitado = !UsuarioAtual.obrigatorio().permissoes().contains(Permissao.PRONTUARIO_LER);
        return fotos.findByLesaoIdOrderByTiradaEmAscCriadoEmAsc(lesaoId).stream().map(f -> new FotoComUrl(f,
                arquivos.urlTemporaria(f.getChave()), arquivos.urlTemporaria(f.getChaveMiniatura()), limitado))
                .toList();
    }

    public FotoComUrl enviarFoto(UUID lesaoId, byte[] conteudo, TipoFoto tipo, LocalDate tiradaEm,
            String observacao) {
        Lesao l = lesao(lesaoId);
        LocalDate data = tiradaEm == null ? LocalDate.now(FUSO) : tiradaEm;
        if (data.isAfter(LocalDate.now(FUSO))) {
            throw new Erros.RegraViolada("data-futura", "A data da foto não pode ser no futuro.");
        }
        ProcessadorDeImagem.Processada p;
        try {
            p = ProcessadorDeImagem.processar(conteudo);
        } catch (ProcessadorDeImagem.ImagemInvalida e) {
            throw new Erros.RegraViolada("imagem-invalida", e.getMessage());
        }
        UUID clinica = UsuarioAtual.obrigatorio().clinicaId();
        UUID id = UUID.randomUUID();
        String base = "clinicas/" + clinica + "/pacientes/" + l.getPacienteId() + "/fotos/" + id;
        arquivos.guardar(base + ".jpg", p.jpeg(), "image/jpeg");
        arquivos.guardar(base + "-miniatura.jpg", p.miniatura(), "image/jpeg");
        FotoClinica f = fotos.save(new FotoClinica(id, l.getPacienteId(), lesaoId, tipo, base + ".jpg", base
                + "-miniatura.jpg", p.largura(), p.altura(), p.jpeg().length, data, vazioParaNulo(observacao),
                UsuarioAtual.obrigatorio().id()));
        acessos.registrar("foto", f.getId(), l.getPacienteId(), AcaoDeAcesso.CRIACAO);
        return new FotoComUrl(f, arquivos.urlTemporaria(f.getChave()), arquivos.urlTemporaria(f
                .getChaveMiniatura()), false);
    }

    private DadosClinicos paciente(UUID id) {
        return pacientes.dadosClinicos(id).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
    }

    private Evolucao evolucao(UUID id) {
        return evolucoes.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Evolução"));
    }

    private Lesao lesao(UUID id) {
        return lesoes.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Lesão"));
    }

    private static void exigirVersao(Long atual, Long informada, String oQue) {
        if (informada == null || !Objects.equals(atual, informada)) {
            throw new Erros.Conflito("versao-desatualizada", oQue + " foi alterada por outra pessoa. Recarregue.");
        }
    }

    private static <T> T regra(Supplier<T> acao) {
        try {
            return acao.get();
        } catch (RegraDoProntuario e) {
            throw new Erros.RegraViolada("regra-do-prontuario", e.getMessage());
        }
    }

    private static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private CamposDaAnamnese ler(String dados) {
        return json.readValue(dados, CamposDaAnamnese.class);
    }

    private String escrever(CamposDaAnamnese campos) {
        return json.writeValueAsString(campos);
    }
}
