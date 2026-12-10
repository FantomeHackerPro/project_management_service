package fr.ece.project_management_service.integration.config;

import fr.ece.project_management_service.configs.properties.AppProperties;
import fr.ece.project_management_service.integration.auth.ClientCredentialsTokenProvider;
import fr.ece.project_management_service.integration.auth.ServiceTokenProvider;
import fr.ece.project_management_service.integration.identity.AspenAccountStatus;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.RestIdentityClient;
import fr.ece.project_management_service.integration.identity.StubIdentityClient;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import fr.ece.project_management_service.integration.security.RestSecurityDecisionClient;
import fr.ece.project_management_service.integration.security.SecurityDecision;
import fr.ece.project_management_service.integration.security.SecurityDecisionClient;
import fr.ece.project_management_service.integration.security.StubSecurityDecisionClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Câblage du module {@code integration} (CON-008 / OQ-002).
 *
 * <p>Par défaut, les <strong>stubs documentés</strong> sont exposés (contrats Identity/Security non
 * finalisés). Le passage en mode réel se fait par configuration ({@code
 * app.integration.security.mode=rest}, {@code app.integration.identity.mode=rest}), auquel cas les
 * implémentations REST + Client Credentials + Resilience4j sont instanciées.
 */
@Configuration
@EnableConfigurationProperties({IntegrationProperties.class, AppProperties.class})
public class IntegrationConfig {

  @Bean
  @ConditionalOnProperty(
      prefix = "app.integration.security",
      name = "mode",
      havingValue = IntegrationProperties.MODE_STUB,
      matchIfMissing = true)
  SecurityDecisionClient stubSecurityDecisionClient(IntegrationProperties properties) {
    return new StubSecurityDecisionClient(
        SecurityDecision.parse(properties.security().stubDecision()));
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "app.integration.security",
      name = "mode",
      havingValue = IntegrationProperties.MODE_REST)
  SecurityDecisionClient restSecurityDecisionClient(
      ServiceTokenProvider tokenProvider, IntegrationProperties properties, AppProperties app) {
    return new RestSecurityDecisionClient(
        client(properties.security().baseUrl(), properties.resilience()),
        tokenProvider,
        properties.security().decisionPath(),
        app.correlationId().header(),
        ResilienceExecutor.from("securityDecision", properties.resilience()));
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "app.integration.identity",
      name = "mode",
      havingValue = IntegrationProperties.MODE_STUB,
      matchIfMissing = true)
  IdentityClient stubIdentityClient(IntegrationProperties properties) {
    return new StubIdentityClient(AspenAccountStatus.parse(properties.identity().stubStatus()));
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "app.integration.identity",
      name = "mode",
      havingValue = IntegrationProperties.MODE_REST)
  IdentityClient restIdentityClient(
      ServiceTokenProvider tokenProvider, IntegrationProperties properties, AppProperties app) {
    return new RestIdentityClient(
        client(properties.identity().baseUrl(), properties.resilience()),
        tokenProvider,
        properties.identity().profilePath(),
        app.correlationId().header(),
        ResilienceExecutor.from("identityLookup", properties.resilience()));
  }

  @Bean
  @Conditional(RestModeCondition.class)
  ServiceTokenProvider serviceTokenProvider(IntegrationProperties properties) {
    RestClient tokenClient =
        RestClient.builder().requestFactory(requestFactory(properties.resilience())).build();
    return new ClientCredentialsTokenProvider(tokenClient, properties.clientCredentials());
  }

  private static RestClient client(String baseUrl, IntegrationProperties.Resilience resilience) {
    return RestClient.builder().requestFactory(requestFactory(resilience)).baseUrl(baseUrl).build();
  }

  private static SimpleClientHttpRequestFactory requestFactory(
      IntegrationProperties.Resilience resilience) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) resilience.connectTimeout().toMillis());
    factory.setReadTimeout((int) resilience.readTimeout().toMillis());
    return factory;
  }
}
