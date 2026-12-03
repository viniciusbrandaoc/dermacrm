package br.com.dermacrm.notificacoes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.dermacrm.agenda.AgendamentoCancelado;
import br.com.dermacrm.compartilhado.email.EnviadorDeEmail;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.notificacoes.adapter.CanalWhatsApp;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.RelacionamentoApi;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Retentativas e "fila morta": três falhas viram uma mensagem FALHA, sem derrubar o evento. */
class NotificacoesServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void depoisDeTresFalhasRegistraMensagemComFalhaSemLancar() {
        var sistema = mock(OperacaoDeSistema.class);
        when(sistema.comoClinica(any(), any())).thenAnswer(i -> ((Supplier<Object>) i.getArgument(1)).get());
        var mensagens = mock(MensagemRepository.class);
        when(mensagens.registrarEvento(anyString(), any(), any())).thenReturn(1);
        var pacientes = mock(PacientesApi.class);
        UUID pacienteId = UUID.randomUUID();
        when(pacientes.contato(pacienteId)).thenReturn(Optional.of(new PacientesApi.Contato(pacienteId,
                "Maria Silva", "(61) 99999-1234", null)));
        var whatsApp = mock(CanalWhatsApp.class);
        doThrow(new IllegalStateException("fora do ar")).when(whatsApp).enviar(anyString(), anyString());
        var servico = new NotificacoesService(sistema, mensagens, pacientes, mock(RelacionamentoApi.class), whatsApp,
                mock(EnviadorDeEmail.class), Clock.systemUTC());

        servico.aoCancelarAgendamento(new AgendamentoCancelado(UUID.randomUUID(), UUID.randomUUID(), pacienteId, UUID
                .randomUUID(), Instant.parse("2032-02-02T13:00:00Z"), Instant.parse("2032-02-02T13:30:00Z")));

        var captor = ArgumentCaptor.forClass(MensagemEnviada.class);
        verify(mensagens).save(captor.capture());
        MensagemEnviada m = captor.getValue();
        assertThat(m.getStatus()).isEqualTo(MensagemEnviada.Status.FALHA);
        assertThat(m.getTentativas()).isEqualTo(3);
        assertThat(m.getErro()).isEqualTo("IllegalStateException");
        assertThat(m.getDestino()).as("telefone mascarado").isEqualTo("(**) *****-1234");
        assertThat(List.of(m.getConteudo())).allMatch(c -> !c.contains("99999"));
    }
}
