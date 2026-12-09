package fr.ece.project_management_service.reporting.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration du module {@code reporting}.
 *
 * <p>Active les propriétés typées du module (BP-041/BP-042). Aucune entité ni table propre : le
 * module agrège en lecture seule via les contrats inter-modules.
 */
@Configuration
@EnableConfigurationProperties(ReportingProperties.class)
public class ReportingConfig {}
