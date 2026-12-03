package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.pdf.DocumentoPdf;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.TermoAssinado;
import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import br.com.dermacrm.procedimentos.domain.TermoConsentimento;
import br.com.dermacrm.procedimentos.repository.ModeloTermoRepository;
import br.com.dermacrm.procedimentos.repository.TermoConsentimentoRepository;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Modelos de termo com versão e assinatura pelo paciente (nome digitado, aceite, data e IP do servidor). */
@Service
@Transactional
public class TermosService {

    private final ModeloTermoRepository modelos;
    private final TermoConsentimentoRepository termos;
    private final PacientesApi pacientes;
    private final RegistroDeAcesso acessos;
    private final ApplicationEventPublisher eventos;
    private final AdministracaoApi administracao;

    /** PDF pronto para baixar. */
    public record ArquivoPdf(String nome, byte[] conteudo) {
    }

    private static final DateTimeFormatter DATA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(
            ZoneId.of("America/Sao_Paulo"));

    TermosService(ModeloTermoRepository modelos, TermoConsentimentoRepository termos, PacientesApi pacientes,
            RegistroDeAcesso acessos, ApplicationEventPublisher eventos, AdministracaoApi administracao) {
        this.modelos = modelos;
        this.termos = termos;
        this.pacientes = pacientes;
        this.acessos = acessos;
        this.eventos = eventos;
        this.administracao = administracao;
    }

    @Transactional(readOnly = true)
    public List<ModeloTermo> listarModelos(boolean inativos) {
        return modelos.listar(inativos);
    }

    public ModeloTermo criarModelo(String titulo, String conteudo) {
        return modelos.save(new ModeloTermo(titulo, conteudo));
    }

    public ModeloTermo alterarModelo(UUID id, String titulo, String conteudo, boolean ativo) {
        ModeloTermo m = modelos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Modelo de termo"));
        m.atualizar(titulo, conteudo, ativo);
        return m;
    }

    @Transactional(readOnly = true)
    public List<TermoConsentimento> doPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
        acessos.registrar("termo", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        return termos.doPaciente(pacienteId);
    }

    /** PDF do termo assinado: cópia do texto, nome digitado, data e IP. Grava o acesso como exportação. */
    @Transactional(readOnly = true)
    public ArquivoPdf pdf(UUID termoId) {
        TermoConsentimento t = termos.findById(termoId).orElseThrow(() -> new Erros.NaoEncontrado("Termo"));
        acessos.registrar("termo", termoId, t.getPacienteId(), AcaoDeAcesso.EXPORTACAO);
        String clinica = administracao.cabecalhoDeDocumento(t.getColhidoPor()).map(
                AdministracaoApi.CabecalhoDeDocumento::clinicaNome).orElse("Clínica");
        String paciente = pacientes.resumo(t.getPacienteId()).map(PacientesApi.PacienteResumo::nome).orElse("");
        byte[] pdf = DocumentoPdf.novo(clinica, t.getTitulo() + " (versão " + t.getVersaoTexto() + ")").campo(
                "Paciente", paciente).espaco().paragrafo(t.getConteudo()).espaco().campo("Assinado por", t
                        .getNomeAssinante())
                .campo("Data e hora", DATA_E_HORA.format(t.getAssinadoEm())).campo(
                        "IP", t.getIp())
                .gerar();
        return new ArquivoPdf("termo-" + termoId.toString().substring(0, 8) + ".pdf", pdf);
    }

    public TermoConsentimento assinar(UUID pacienteId, UUID modeloId, String nomeAssinante, String ip,
            UUID colhidoPor) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        ModeloTermo modelo = modelos.findById(modeloId).filter(m -> m.isAtivo()).orElseThrow(
                () -> new Erros.RegraViolada("modelo-inexistente", "Modelo de termo não encontrado ou desativado."));
        TermoConsentimento t = termos
                .saveAndFlush(new TermoConsentimento(pacienteId, modelo, nomeAssinante, ipSeguro(ip),
                        colhidoPor));
        acessos.registrar("termo", t.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        eventos.publishEvent(new TermoAssinado(t.getId(), t.getClinicaId(), pacienteId, modeloId, t
                .getAssinadoEm()));
        return t;
    }

    private static final int TAMANHO_MAXIMO_DO_IP = 45;
    private static final java.util.regex.Pattern IPV4 = java.util.regex.Pattern.compile(
            "\\d{1,3}(\\.\\d{1,3}){3}");
    private static final java.util.regex.Pattern IPV6 = java.util.regex.Pattern.compile("[0-9a-fA-F:.]{2,45}");

    /**
     * IP literal válido (IPv4 ou IPv6) ou, se o valor for estranho, o texto cru truncado em 45 caracteres.
     * Só valida literais (octetos conferidos à mão no IPv4): nunca resolve nome, então não há consulta de DNS nem erro 500.
     */
    static String ipSeguro(String bruto) {
        String ip = bruto == null ? "" : bruto.trim();
        if (IPV4.matcher(ip).matches() && java.util.Arrays.stream(ip.split("\\.")).allMatch(o -> Integer.parseInt(
                o) <= 255)) {
            return ip;
        }
        if (ip.contains(":") && IPV6.matcher(ip).matches()) {
            try {
                // Com ":" o JDK trata como literal IPv6: não consulta DNS.
                java.net.InetAddress.getByName(ip);
                return ip;
            } catch (java.net.UnknownHostException e) {
                // Literal malformado: cai no valor cru truncado abaixo.
            }
        }
        if (ip.isEmpty()) {
            return "desconhecido";
        }
        return ip.length() > TAMANHO_MAXIMO_DO_IP ? ip.substring(0, TAMANHO_MAXIMO_DO_IP) : ip;
    }
}
