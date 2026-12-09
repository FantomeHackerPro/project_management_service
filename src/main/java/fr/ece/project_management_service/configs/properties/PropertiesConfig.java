package fr.ece.project_management_service.configs.properties;

import fr.ece.project_management_service.configs.security.CorsProperties;
import fr.ece.project_management_service.configs.security.JwtProperties;
import fr.ece.project_management_service.configs.security.SecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Active le binding des propriétés applicatives typées (BP-041 / BP-042). */
@Configuration
@EnableConfigurationProperties({
  AppProperties.class,
  JwtProperties.class,
  CorsProperties.class,
  SecurityProperties.class
})
public class PropertiesConfig {}
