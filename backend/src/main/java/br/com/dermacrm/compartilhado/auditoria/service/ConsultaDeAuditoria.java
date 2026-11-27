package br.com.dermacrm.compartilhado.auditoria.service;

import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.repository.LogAcessoRepository;
import br.com.dermacrm.compartilhado.web.Pagina;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaDeAuditoria {

    public record RegistroDeAcessoDto(UUID id, UUID usuarioId, UUID pacienteId, String recurso, UUID recursoId,
            AcaoDeAcesso acao, String ip, String correlacaoId, Instant criadoEm) {
    }

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private final LogAcessoRepository repositorio;

    ConsultaDeAuditoria(LogAcessoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public Pagina<RegistroDeAcessoDto> acessos(UUID pacienteId, UUID usuarioId, LocalDate de, LocalDate ate,
            int pagina, int tamanho) {
        LocalDate fim = ate == null ? LocalDate.now(FUSO) : ate;
        LocalDate inicio = de == null ? fim.minusDays(30) : de;
        var page = repositorio.buscar(pacienteId, usuarioId, inicio.atStartOfDay(FUSO).toInstant(),
                fim.plusDays(1).atStartOfDay(FUSO).toInstant(), PageRequest.of(Math.max(0, pagina),
                        Math.clamp(tamanho, 1, 200)));
        return Pagina.de(page, l -> new RegistroDeAcessoDto(l.getId(), l.getUsuarioId(), l.getPacienteId(),
                l.getRecurso(), l.getRecursoId(), l.getAcao(), l.getIp(), l.getCorrelacaoId(), l.getCriadoEm()));
    }
}
