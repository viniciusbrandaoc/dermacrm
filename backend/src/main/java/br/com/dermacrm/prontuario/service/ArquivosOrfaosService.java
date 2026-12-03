package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.seguranca.ContextoDeTenant;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import br.com.dermacrm.prontuario.repository.FotoClinicaRepository;
import br.com.dermacrm.prontuario.repository.LaudoRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Arquivos do bucket (fotos, miniaturas e laudos) sem registro no banco, da clínica atual. Nunca apaga sozinho:
 * a remoção exige pedido explícito do administrador e cada arquivo removido grava {@code log_acesso}.
 * Objetos com menos de uma hora ficam fora da lista: um envio em andamento grava o arquivo antes da linha.
 */
@Service
public class ArquivosOrfaosService {

    private static final Logger log = LoggerFactory.getLogger(ArquivosOrfaosService.class);
    static final Duration CARENCIA = Duration.ofHours(1);
    private static final Pattern CHAVE = Pattern.compile("^clinicas/[^/]+/pacientes/([^/]+)/(fotos|laudos)/[^/]+$");

    public record Orfao(String chave, long tamanhoBytes, Instant modificadoEm, UUID pacienteId) {
    }

    private final ArmazenamentoDeArquivos arquivos;
    private final FotoClinicaRepository fotos;
    private final LaudoRepository laudos;
    private final RegistroDeAcesso acessos;
    private final OperacaoDeSistema sistema;
    private final AdministracaoApi administracao;

    ArquivosOrfaosService(ArmazenamentoDeArquivos arquivos, FotoClinicaRepository fotos, LaudoRepository laudos,
            RegistroDeAcesso acessos, OperacaoDeSistema sistema, AdministracaoApi administracao) {
        this.arquivos = arquivos;
        this.fotos = fotos;
        this.laudos = laudos;
        this.acessos = acessos;
        this.sistema = sistema;
        this.administracao = administracao;
    }

    @Transactional(readOnly = true)
    public List<Orfao> listar() {
        return listar(Instant.now());
    }

    /** Com o relógio injetado para o teste poder "envelhecer" os objetos. */
    @Transactional(readOnly = true)
    public List<Orfao> listar(Instant agora) {
        Set<String> registradas = new HashSet<>(fotos.chavesRegistradas());
        registradas.addAll(laudos.chavesRegistradas());
        String prefixo = "clinicas/" + ContextoDeTenant.atual() + "/pacientes/";
        return arquivos.listar(prefixo).stream()
                .filter(o -> !registradas.contains(o.chave()))
                .filter(o -> o.modificadoEm().isBefore(agora.minus(CARENCIA)))
                .map(o -> {
                    Matcher m = CHAVE.matcher(o.chave());
                    return m.matches()
                            ? new Orfao(o.chave(), o.tamanhoBytes(), o.modificadoEm(), uuidOuNulo(m.group(1)))
                            : null;
                })
                .filter(o -> o != null)
                .toList();
    }

    /**
     * Remove só o que continua órfão agora: chave que passou a ter registro, ou que nunca foi órfã, é ignorada.
     * Devolve quantos arquivos apagou.
     */
    @Transactional
    public int remover(Collection<String> chaves, Instant agora) {
        Set<String> pedidas = new HashSet<>(chaves);
        int removidos = 0;
        for (Orfao o : listar(agora)) {
            if (pedidas.contains(o.chave())) {
                arquivos.remover(o.chave());
                acessos.registrar(recursoDeAuditoria(o.chave()), null, o.pacienteId(), AcaoDeAcesso.EXCLUSAO);
                removidos++;
            }
        }
        log.info("Arquivos órfãos removidos pelo administrador: {}", removidos);
        return removidos;
    }

    /** Tarefa semanal: confere clínica por clínica e só registra o total no log, sem apagar nada. */
    public int conferirTodasAsClinicas() {
        int total = 0;
        for (UUID clinicaId : sistema.comoSistema(administracao::clinicasAtivas)) {
            try {
                int n = sistema.comoClinica(clinicaId, () -> listar().size());
                if (n > 0) {
                    log.warn("Clínica {} tem {} arquivo(s) órfão(s) no bucket; revise na tela LGPD", clinicaId, n);
                }
                total += n;
            } catch (RuntimeException e) {
                log.error("Falha ao conferir arquivos órfãos da clínica {}", clinicaId, e);
            }
        }
        return total;
    }

    private static UUID uuidOuNulo(String texto) {
        try {
            return UUID.fromString(texto);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** "arquivo-orfao:" e os 32 primeiros hex do SHA-256 da chave: identifica o arquivo sem gravar o caminho. */
    static String recursoDeAuditoria(String chave) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(chave.getBytes(StandardCharsets.UTF_8));
            return "arquivo-orfao:" + HexFormat.of().formatHex(hash, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}
