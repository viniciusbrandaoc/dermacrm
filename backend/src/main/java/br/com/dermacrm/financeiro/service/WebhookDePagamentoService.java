package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.PagamentoConfirmado;
import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

/**
 * Único lugar onde uma cobrança vira PAGA ou ESTORNADA. O webhook chega sem usuário: o token por
 * cabeçalho autentica o gateway; a clínica sai da cobrança achada pelo id externo (busca de sistema,
 * só para isso) e o resto roda no tenant dela. O id do evento do gateway torna a entrega idempotente.
 */
@Service
public class WebhookDePagamentoService {

    private static final Logger log = LoggerFactory.getLogger(WebhookDePagamentoService.class);

    public enum Tipo {
        PAGAMENTO_CONFIRMADO, PAGAMENTO_ESTORNADO
    }

    public enum Resultado {
        PROCESSADO, REPETIDO, IGNORADO
    }

    /** O que o gateway manda: id do evento (idempotência), tipo e id da cobrança no gateway. */
    public record Evento(String id, String tipo, String idExterno) {
    }

    private record Alvo(UUID cobrancaId, UUID clinicaId) {
    }

    private final OperacaoDeSistema sistema;
    private final CobrancaRepository cobrancas;
    private final ItemOrcamentoRepository itens;
    private final ProcedimentosApi procedimentos;
    private final ApplicationEventPublisher eventos;
    private final String token;
    private final byte[] hashDoToken;

    WebhookDePagamentoService(OperacaoDeSistema sistema, CobrancaRepository cobrancas, ItemOrcamentoRepository itens,
            ProcedimentosApi procedimentos, ApplicationEventPublisher eventos,
            Environment ambiente, @Value("${dermacrm.financeiro.webhook-token:}") String configurado) {
        this.sistema = sistema;
        this.cobrancas = cobrancas;
        this.itens = itens;
        this.procedimentos = procedimentos;
        this.eventos = eventos;
        // Na demo e no local, sem token configurado nasce um aleatório a cada subida (a simulação usa o
        // interno).
        // Fora deles, sem token nada passa: o webhook fica fechado em vez de aberto.
        String token = configurado;
        if (token.isBlank() && ambiente.acceptsProfiles(Profiles.of("demo", "local"))) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            token = HexFormat.of().formatHex(bytes);
        }
        this.token = token;
        this.hashDoToken = token.isBlank() ? null : sha256(token);
    }

    /** Usado só pela simulação do perfil demo: assina com o mesmo token e segue o caminho real. */
    public Resultado simular(String idExterno, Tipo tipo) {
        return processar(token, new Evento("sim_" + UUID.randomUUID(), tipo.name(), idExterno));
    }

    public Resultado processar(String tokenRecebido, Evento e) {
        if (!tokenConfere(tokenRecebido)) {
            throw new Erros.NaoAutenticado("webhook-nao-autorizado", "Token do webhook inválido.");
        }
        if (e == null || vazio(e.id()) || vazio(e.tipo()) || vazio(e.idExterno()) || e.id().length() > 120) {
            throw new Erros.RegraViolada("evento-invalido", "Evento sem id, tipo ou cobrança.");
        }
        Tipo tipo;
        try {
            tipo = Tipo.valueOf(e.tipo());
        } catch (IllegalArgumentException ex) {
            throw new Erros.RegraViolada("evento-invalido", "Tipo de evento desconhecido.");
        }
        Optional<Alvo> alvo = sistema.comoSistema(() -> cobrancas.findByIdExterno(e.idExterno()).map(
                c -> new Alvo(c.getId(), c.getClinicaId())));
        if (alvo.isEmpty()) {
            // 200 sem efeito: o gateway não deve ficar repetindo um evento de cobrança que não é nossa.
            log.warn("Webhook de pagamento para cobrança desconhecida (evento {})", e.id());
            return Resultado.IGNORADO;
        }
        return sistema.comoClinica(alvo.get().clinicaId(), () -> aplicar(alvo.get(), e.id(), tipo));
    }

    private Resultado aplicar(Alvo alvo, String idEvento, Tipo tipo) {
        Instant agora = Instant.now();
        if (cobrancas.registrarEvento(idEvento, alvo.clinicaId(), alvo.cobrancaId(), tipo.name(), agora) == 0) {
            return Resultado.REPETIDO;
        }
        Cobranca c = cobrancas.findById(alvo.cobrancaId()).orElseThrow();
        switch (tipo) {
            case PAGAMENTO_CONFIRMADO -> {
                if (c.pagar(agora)) {
                    marcarPacotesComoPagos(c, agora);
                    eventos.publishEvent(new PagamentoConfirmado(c.getId(), c.getClinicaId(), c.getPacienteId(), c
                            .getOrcamentoId(), c.getValor(), agora));
                } else if (c.getStatus() == StatusCobranca.CANCELADO) {
                    log.warn("Pagamento recebido para cobrança cancelada {}", c.getId());
                }
            }
            case PAGAMENTO_ESTORNADO -> {
                if (c.estornar(agora)) {
                    desmarcarPacotes(c);
                }
            }
        }
        return Resultado.PROCESSADO;
    }

    private List<UUID> pacotesDe(Cobranca c) {
        if (c.getOrcamentoId() == null) {
            return List.of();
        }
        return itens.findByOrcamentoId(c.getOrcamentoId()).stream().map(ItemOrcamento::getPacoteId).filter(
                Objects::nonNull).toList();
    }

    private void marcarPacotesComoPagos(Cobranca c, Instant quando) {
        List<UUID> pacotes = pacotesDe(c);
        if (!pacotes.isEmpty()) {
            procedimentos.marcarPacotesPagos(pacotes, quando);
        }
    }

    private void desmarcarPacotes(Cobranca c) {
        List<UUID> pacotes = pacotesDe(c);
        if (!pacotes.isEmpty()) {
            procedimentos.desmarcarPacotesPagos(pacotes);
        }
    }

    /** Comparação em tempo constante: compara os hashes, que têm sempre o mesmo tamanho. */
    private boolean tokenConfere(String recebido) {
        if (hashDoToken == null || recebido == null) {
            return false;
        }
        return MessageDigest.isEqual(hashDoToken, sha256(recebido));
    }

    private static byte[] sha256(String texto) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
