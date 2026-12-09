package fr.ece.project_management_service.configs.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration de la documentation OpenAPI (PMS-NFR-002 / BP-016).
 *
 * <p>Déclare le schéma d'authentification {@code bearer-jwt} (Resource Server Keycloak) appliqué
 * par défaut à toutes les opérations.
 */
@Configuration
public class OpenApiConfig {

  private static final String SECURITY_SCHEME_NAME = "bearer-jwt";

  @Bean
  OpenAPI pmsOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("ASPEN — Project Management Service")
                .description("API REST/JSON du microservice de gestion de projet ASPEN.")
                .version("v1"))
        .components(
            new Components()
                .addSecuritySchemes(
                    SECURITY_SCHEME_NAME,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
  }
}
