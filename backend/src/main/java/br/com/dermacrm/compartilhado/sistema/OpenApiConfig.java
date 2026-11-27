package br.com.dermacrm.compartilhado.sistema;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/** Metadados do contrato OpenAPI 3. Todo endpoint exige o token, salvo os marcados como públicos. */
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(info = @Info(title = "DermaCRM API", version = "v1", description = "API REST do DermaCRM"), servers = @Server(url = "/", description = "Mesma origem"), security = @SecurityRequirement(name = "bearer"))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class OpenApiConfig {
}
