package fr.ece.project_management_service.configs.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriétés de validation des jetons JWT (Resource Server Keycloak).
 *
 * <p>L'absence d'une de ces propriétés fait échouer le démarrage (BP-042). {@code issuer}, {@code
 * audience} et {@code jwkSetUri} sont distincts par environnement (CON-007 / OQ-028).
 */
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(
    @NotBlank String issuer, @NotBlank String audience, @NotBlank String jwkSetUri) {}
