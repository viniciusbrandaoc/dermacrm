package br.com.dermacrm.compartilhado.seguranca;

import java.util.Map;
import java.util.UUID;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/**
 * Liga o filtro por clínica de forma central: toda entidade com {@code @TenantId} é filtrada pelo
 * Hibernate em consultas e buscas por id, e o {@code clinica_id} é preenchido ao gravar.
 */
@Component
class ResolvedorDeTenant implements CurrentTenantIdentifierResolver<UUID>, HibernatePropertiesCustomizer {

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        return ContextoDeTenant.atual();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    @Override
    public boolean isRoot(UUID tenantId) {
        return ContextoDeTenant.RAIZ.equals(tenantId);
    }

    @Override
    public void customize(Map<String, Object> propriedades) {
        propriedades.put(MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
    }
}
