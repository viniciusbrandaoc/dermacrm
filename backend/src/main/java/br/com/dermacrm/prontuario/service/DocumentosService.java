package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.administracao.AdministracaoApi.CabecalhoDeDocumento;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import br.com.dermacrm.prontuario.domain.Atestado;
import br.com.dermacrm.prontuario.domain.ItemDeReceita;
import br.com.dermacrm.prontuario.domain.Laudo;
import br.com.dermacrm.prontuario.domain.Receita;
import br.com.dermacrm.prontuario.domain.RegraDoProntuario;
import br.com.dermacrm.prontuario.repository.AtestadoRepository;
import br.com.dermacrm.prontuario.repository.LaudoRepository;
import br.com.dermacrm.prontuario.repository.ReceitaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Receita, atestado e laudo em PDF do prontuário. Emitir e baixar gravam log_acesso (regra 1). Receita
 * e atestado são imutáveis e o PDF é gerado a cada download; o laudo é o arquivo enviado, guardado no
 * bucket privado e lido por URL assinada.
 */
@Service
@Transactional
public class DocumentosService {

    static final long TAMANHO_MAXIMO_LAUDO = 10L * 1024 * 1024;
    private static final byte[] CABECALHO_PDF = "%PDF".getBytes(StandardCharsets.US_ASCII);
    private static final TypeReference<List<ItemDeReceita>> TIPO_ITENS = new TypeReference<>() {
    };

    private final PacientesApi pacientes;
    private final AdministracaoApi administracao;
    private final ReceitaRepository receitas;
    private final AtestadoRepository atestados;
    private final LaudoRepository laudos;
    private final ArmazenamentoDeArquivos arquivos;
    private final RegistroDeAcesso acessos;
    private final JsonMapper json;

    DocumentosService(PacientesApi pacientes, AdministracaoApi administracao, ReceitaRepository receitas,
            AtestadoRepository atestados, LaudoRepository laudos, ArmazenamentoDeArquivos arquivos,
            RegistroDeAcesso acessos, JsonMapper json) {
        this.pacientes = pacientes;
        this.administracao = administracao;
        this.receitas = receitas;
        this.atestados = atestados;
        this.laudos = laudos;
        this.arquivos = arquivos;
        this.acessos = acessos;
        this.json = json;
    }

    /** Documento já com o nome de quem emitiu, para a lista da tela. */
    public record ReceitaEmitida(Receita receita, List<ItemDeReceita> itens, String profissional) {
    }

    public record AtestadoEmitido(Atestado atestado, String profissional) {
    }

    public record LaudoGuardado(Laudo laudo, String enviadoPor) {
    }

    /** Arquivo pronto para o download, com o tipo e um nome sem dado do paciente. */
    public record ArquivoPdf(String nome, byte[] conteudo) {
    }

    public ReceitaEmitida emitirReceita(UUID pacienteId, List<ItemDeReceita> itens, String observacao) {
        paciente(pacienteId);
        UUID profissional = UsuarioAtual.obrigatorio().id();
        Receita r = receitas.save(new Receita(pacienteId, profissional, json.writeValueAsString(itens),
                vazioParaNulo(observacao), Instant.now()));
        acessos.registrar("receita", r.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        return new ReceitaEmitida(r, itens, nome(profissional));
    }

    @Transactional(readOnly = true)
    public List<ReceitaEmitida> receitas(UUID pacienteId) {
        paciente(pacienteId);
        acessos.registrar("receita", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        var lista = receitas.findByPacienteIdOrderByEmitidaEmDesc(pacienteId);
        Map<UUID, String> nomes = nomes(lista.stream().map(Receita::getProfissionalId).toList());
        return lista.stream().map(r -> new ReceitaEmitida(r, json.readValue(r.getItens(), TIPO_ITENS), nomes.get(r
                .getProfissionalId()))).toList();
    }

    @Transactional(readOnly = true)
    public ArquivoPdf pdfDaReceita(UUID id) {
        Receita r = receitas.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Receita"));
        acessos.registrar("receita", id, r.getPacienteId(), AcaoDeAcesso.EXPORTACAO);
        byte[] pdf = GeradorDePdf.receita(r, json.readValue(r.getItens(), TIPO_ITENS), cabecalho(r
                .getProfissionalId()), paciente(r.getPacienteId()));
        return new ArquivoPdf("receita-" + curto(id) + ".pdf", pdf);
    }

    public AtestadoEmitido emitirAtestado(UUID pacienteId, int dias, LocalDate data, String cid,
            boolean cidAutorizado, String observacao) {
        paciente(pacienteId);
        UUID profissional = UsuarioAtual.obrigatorio().id();
        Atestado a;
        try {
            a = new Atestado(pacienteId, profissional, dias, data, vazioParaNulo(cid), cidAutorizado,
                    vazioParaNulo(observacao), Instant.now());
        } catch (RegraDoProntuario e) {
            throw new Erros.RegraViolada("cid-sem-autorizacao", e.getMessage());
        }
        atestados.save(a);
        acessos.registrar("atestado", a.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        return new AtestadoEmitido(a, nome(profissional));
    }

    @Transactional(readOnly = true)
    public List<AtestadoEmitido> atestados(UUID pacienteId) {
        paciente(pacienteId);
        acessos.registrar("atestado", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        var lista = atestados.findByPacienteIdOrderByEmitidoEmDesc(pacienteId);
        Map<UUID, String> nomes = nomes(lista.stream().map(Atestado::getProfissionalId).toList());
        return lista.stream().map(a -> new AtestadoEmitido(a, nomes.get(a.getProfissionalId()))).toList();
    }

    @Transactional(readOnly = true)
    public ArquivoPdf pdfDoAtestado(UUID id) {
        Atestado a = atestados.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Atestado"));
        acessos.registrar("atestado", id, a.getPacienteId(), AcaoDeAcesso.EXPORTACAO);
        byte[] pdf = GeradorDePdf.atestado(a, cabecalho(a.getProfissionalId()), paciente(a.getPacienteId()));
        return new ArquivoPdf("atestado-" + curto(id) + ".pdf", pdf);
    }

    public LaudoGuardado enviarLaudo(UUID pacienteId, String titulo, byte[] conteudo) {
        paciente(pacienteId);
        if (titulo == null || titulo.isBlank() || titulo.strip().length() > 160) {
            throw new Erros.RegraViolada("titulo-invalido", "Informe o título do laudo, com até 160 caracteres.");
        }
        if (conteudo.length == 0) {
            throw new Erros.RegraViolada("arquivo-vazio", "Escolha um arquivo PDF.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_LAUDO) {
            throw new Erros.RegraViolada("arquivo-grande", "O laudo pode ter no máximo 10 MB.");
        }
        // O tipo declarado pelo navegador não vale: só o cabeçalho do próprio arquivo.
        if (!Arrays.equals(conteudo, 0, CABECALHO_PDF.length, CABECALHO_PDF, 0, CABECALHO_PDF.length)
                || !terminaComEof(conteudo)) {
            throw new Erros.RegraViolada("pdf-invalido", "O arquivo não é um PDF válido.");
        }
        UUID id = UUID.randomUUID();
        UUID usuario = UsuarioAtual.obrigatorio().id();
        String chave = "clinicas/" + UsuarioAtual.obrigatorio().clinicaId() + "/pacientes/" + pacienteId
                + "/laudos/" + id + ".pdf";
        arquivos.guardar(chave, conteudo, "application/pdf");
        Laudo l = laudos.save(new Laudo(id, pacienteId, titulo.strip(), chave, conteudo.length, usuario));
        acessos.registrar("laudo", id, pacienteId, AcaoDeAcesso.CRIACAO);
        return new LaudoGuardado(l, nome(usuario));
    }

    @Transactional(readOnly = true)
    public List<LaudoGuardado> laudos(UUID pacienteId) {
        paciente(pacienteId);
        acessos.registrar("laudo", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        var lista = laudos.findByPacienteIdOrderByCriadoEmDesc(pacienteId);
        Map<UUID, String> nomes = nomes(lista.stream().map(Laudo::getEnviadoPor).toList());
        return lista.stream().map(l -> new LaudoGuardado(l, nomes.get(l.getEnviadoPor()))).toList();
    }

    /** URL assinada de 5 minutos; o navegador nunca recebe a chave do bucket. */
    @Transactional(readOnly = true)
    public String urlDoLaudo(UUID id) {
        Laudo l = laudos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Laudo"));
        acessos.registrar("laudo", id, l.getPacienteId(), AcaoDeAcesso.LEITURA);
        return arquivos.urlDeDownload(l.getChave(), "laudo-" + curto(id) + ".pdf", "application/pdf");
    }

    /** PDF de verdade fecha com %%EOF nos últimos 1024 bytes; barra HTML com cabeçalho falso. */
    private static boolean terminaComEof(byte[] conteudo) {
        String fim = new String(conteudo, Math.max(0, conteudo.length - 1024), Math.min(conteudo.length, 1024),
                StandardCharsets.ISO_8859_1);
        return fim.contains("%%EOF");
    }

    private String paciente(UUID id) {
        return pacientes.dadosClinicos(id).orElseThrow(() -> new Erros.NaoEncontrado("Paciente")).nome();
    }

    private CabecalhoDeDocumento cabecalho(UUID profissionalId) {
        return administracao.cabecalhoDeDocumento(profissionalId).orElseThrow(() -> new Erros.NaoEncontrado(
                "Profissional"));
    }

    private String nome(UUID usuarioId) {
        return administracao.cabecalhoDeDocumento(usuarioId).map(CabecalhoDeDocumento::profissionalNome).orElse(
                "Profissional");
    }

    private Map<UUID, String> nomes(List<UUID> ids) {
        Map<UUID, String> nomes = new HashMap<>();
        ids.stream().distinct().forEach(id -> nomes.put(id, nome(id)));
        return nomes;
    }

    private static String curto(UUID id) {
        return id.toString().substring(0, 8);
    }

    private static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
