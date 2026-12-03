package br.com.dermacrm.notificacoes.adapter;

/**
 * Envio de mensagem por WhatsApp atrás de adaptador. Hoje só existe o falso; o da Meta entra depois
 * sem mudar quem envia. Falha de envio é {@link RuntimeException}.
 */
public interface CanalWhatsApp {

    void enviar(String telefone, String texto);
}
