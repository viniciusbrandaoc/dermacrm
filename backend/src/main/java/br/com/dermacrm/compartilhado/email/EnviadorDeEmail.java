package br.com.dermacrm.compartilhado.email;

/** Adaptador de email. Trocar de fornecedor (SMTP, SES) não muda quem envia. */
public interface EnviadorDeEmail {

    void enviar(String para, String assunto, String texto);
}
