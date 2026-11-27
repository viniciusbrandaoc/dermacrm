/**
 * Notificações: consome eventos e envia WhatsApp e email por adaptadores.
 *
 * <p>API pública: só os tipos deste pacote raiz (serviços e eventos). Subpacotes são internos e o
 * teste de modularidade falha se outro módulo os usar.
 */
@org.springframework.modulith.ApplicationModule(displayName = "notificacoes")
package br.com.dermacrm.notificacoes;
