package fr.ece.project_management_service.integration.config;

import fr.ece.project_management_service.configs.properties.AppProperties;
import fr.ece.project_management_service.configs.security.CurrentAccessToken;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.auth.ClientCredentialsTokenProvider;
import fr.ece.project_management_service.integration.auth.ServiceTokenProvider;
import fr.ece.project_management_service.integration.identity.AspenAccountStatus;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.RestIdentityClient;
import fr.ece.project_management_service.integration.identity.StubIdentityClient;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import fr.ece.project_management_service.integration.security.RestSecurityServiceClient;
import fr.ece.project_management_service.integration.security.SecurityServiceClient;
import fr.ece.project_management_service.integration.security.StubSecurityServiceClient;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Câblage du module {@code integration} (clients sortants Identity &amp; Security).
 *
 * <p>Par défaut, les <strong>stubs documentés</strong> sont exposés ; le passage en mode réel se
 * fait par configuration ({@code app.integration.security.mode=rest}, {@code
 * app.integration.identity.mode=rest}).
 *
 * <p>Le client Security est aligné sur le PRD §4/§10 (option B) : il transmet le <strong>JWT
 * utilisateur entrant</strong>, sans jeton de service. L'identité de service (Client Credentials)
 * reste utilisée pour les appels Identity, dont le contrat est distinct.
 *
 * <p>La configuration transverse du client Security (URL externe, temps de connexion/lecture,
 * en-tête de corrélation) est externalisée dans {@link IntegrationProperties} et {@link
 * AppProperties} (SEC-INT-NF-003 / NF-005).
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
  SecurityServiceClient stubSecurityServiceClient(IntegrationProperties properties) {
    return new StubSecurityServiceClient(
        Decision.fromValue(properties.security().stubDecision()).orElse(Decision.DENY));
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "app.integration.security",
      name = "mode",
      havingValue = IntegrationProperties.MODE_REST)
  SecurityServiceClient restSecurityServiceClient(
      CurrentAccessToken accessToken,
      IntegrationProperties properties,
      AppProperties app,
      MeterRegistry meterRegistry) {
    return new RestSecurityServiceClient(
        client(properties.security().baseUrl(), properties.resilience()),
        accessToken::value,
        properties.security().decisionPath(),
        app.correlationId().header(),
        ResilienceExecutor.from("securityDecision", properties.resilience()),
        meterRegistry);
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
