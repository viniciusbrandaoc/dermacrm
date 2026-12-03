package br.com.dermacrm.lgpd.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.FinanceiroApi;
import br.com.dermacrm.notificacoes.NotificacoesApi;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import br.com.dermacrm.prontuario.ProntuarioApi;
import br.com.dermacrm.relacionamento.RelacionamentoApi;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monta o pacote de dados do titular (LGPD art. 18, II e V). Cada módulo entrega a sua parte pela API pública; esta
 * classe só junta, confere que o paciente é da clínica atual (404 se não for) e registra a exportação em
 * {@code log_acesso}. Arquivos binários (fotos e laudos) não entram: só os metadados.
 */
@Service
public class ExportacaoDoTitularService {

    private final PacientesApi pacientes;
    private final AgendaApi agenda;
    private final ProntuarioApi prontuario;
    private final ProcedimentosApi procedimentos;
    private final FinanceiroApi financeiro;
    private final RelacionamentoApi relacionamento;
    private final NotificacoesApi notificacoes;
    private final RegistroDeAcesso acessos;

    ExportacaoDoTitularService(PacientesApi pacientes, AgendaApi agenda, ProntuarioApi prontuario,
            ProcedimentosApi procedimentos, FinanceiroApi financeiro, RelacionamentoApi relacionamento,
            NotificacoesApi notificacoes, RegistroDeAcesso acessos) {
        this.pacientes = pacientes;
        this.agenda = agenda;
        this.prontuario = prontuario;
        this.procedimentos = procedimentos;
        this.financeiro = financeiro;
        this.relacionamento = relacionamento;
        this.notificacoes = notificacoes;
        this.acessos = acessos;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportar(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
        Map<String, Object> pacote = new LinkedHashMap<>();
        pacote.put("geradoEm", Instant.now());
        pacote.put("titularId", pacienteId);
        for (Map<String, List<Map<String, Object>>> parte : List.of(pacientes.dadosDoTitular(pacienteId), agenda
                .dadosDoTitular(pacienteId), prontuario.dadosDoTitular(pacienteId),
                procedimentos.dadosDoTitular(
                        pacienteId),
                financeiro.dadosDoTitular(pacienteId), relacionamento.dadosDoTitular(
                        pacienteId),
                notificacoes.dadosDoTitular(pacienteId))) {
            pacote.putAll(parte);
        }
        acessos.registrar("exportacao-titular", pacienteId, pacienteId, AcaoDeAcesso.EXPORTACAO);
        return pacote;
    }
}
