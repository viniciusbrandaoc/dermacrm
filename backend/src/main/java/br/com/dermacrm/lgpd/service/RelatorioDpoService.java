package br.com.dermacrm.lgpd.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.service.ConsultaDeAuditoria;
import br.com.dermacrm.compartilhado.web.Pagina;
import br.com.dermacrm.pacientes.PacientesApi;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relatório do DPO: quem acessou o prontuário de quem, quando e de onde. Reaproveita a trilha de auditoria
 * ({@code log_acesso}) e acrescenta os nomes de usuário e paciente. Só metadados, nunca conteúdo clínico.
 */
@Service
public class RelatorioDpoService {

    public record Acesso(UUID id, UUID usuarioId, String usuarioNome, UUID pacienteId, String pacienteNome,
            String recurso, AcaoDeAcesso acao, String ip, Instant criadoEm) {
    }

    private final ConsultaDeAuditoria auditoria;
    private final AdministracaoApi administracao;
    private final PacientesApi pacientes;

    RelatorioDpoService(ConsultaDeAuditoria auditoria, AdministracaoApi administracao, PacientesApi pacientes) {
        this.auditoria = auditoria;
        this.administracao = administracao;
        this.pacientes = pacientes;
    }

    @Transactional(readOnly = true)
    public Pagina<Acesso> acessos(UUID pacienteId, LocalDate de, LocalDate ate, int pagina, int tamanho) {
        var base = auditoria.acessos(pacienteId, null, de, ate, pagina, tamanho);
        Set<UUID> usuarioIds = base.itens().stream().map(a -> a.usuarioId()).collect(Collectors.toSet());
        Set<UUID> pacienteIds = base.itens().stream().map(a -> a.pacienteId()).filter(Objects::nonNull).collect(
                Collectors.toSet());
        var nomesDeUsuario = administracao.nomesDeUsuarios(usuarioIds);
        var nomesDePaciente = pacientes.resumos(pacienteIds);
        return new Pagina<>(base.itens().stream().map(a -> new Acesso(a.id(), a.usuarioId(), nomesDeUsuario.get(a
                .usuarioId()), a.pacienteId(), a.pacienteId() == null || !nomesDePaciente.containsKey(a.pacienteId())
                        ? null
                        : nomesDePaciente.get(a.pacienteId()).nome(),
                a.recurso(), a.acao(), a.ip(), a.criadoEm()))
                .toList(), base.pagina(), base.tamanho(), base.total());
    }
}
