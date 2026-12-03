/**
 * LGPD: direitos do titular. Exportação dos dados (cada módulo entrega a sua parte pela API pública), pedidos de
 * correção cadastral e relatório de acessos para o DPO.
 *
 * <p>Fica em módulo próprio porque depende de quase todos os outros e ninguém depende dele; assim a exportação
 * não cria ciclo. Nunca grava dado clínico.
 */
@org.springframework.modulith.ApplicationModule(displayName = "lgpd")
package br.com.dermacrm.lgpd;
