/**
 * Infraestrutura transversal: erros em Problem Details, correlação de requisições, entidade base,
 * máscara de dados em log, segurança e auditoria. Não guarda regra de negócio de nenhum módulo.
 *
 * <p>Outros módulos só usam os subpacotes marcados com {@code @NamedInterface}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "compartilhado")
package br.com.dermacrm.compartilhado;
