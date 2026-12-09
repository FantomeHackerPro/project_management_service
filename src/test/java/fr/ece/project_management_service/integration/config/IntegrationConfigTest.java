package fr.ece.project_management_service.integration.config;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.integration.auth.ClientCredentialsTokenProvider;
import fr.ece.project_management_service.integration.auth.ServiceTokenProvider;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.RestIdentityClient;
import fr.ece.project_management_service.integration.identity.StubIdentityClient;
import fr.ece.project_management_service.integration.security.RestSecurityDecisionClient;
import fr.ece.project_management_service.integration.security.SecurityDecisionClient;
import fr.ece.project_management_service.integration.security.StubSecurityDecisionClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Câblage du module {@code integration} : stubs documentés par défaut, implémentations réelles et
 * identité de service en mode {@code rest} (CON-008 / OQ-002).
 */
class IntegrationConfigTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner().withUserConfiguration(IntegrationConfig.class);

  @Test
  void exposesDocumentedStubsByDefaultWithoutServiceIdentity() {
    runner.run(
        context -> {
          assertThat(context).hasNotFailed();
          assertThat(context.getBean(SecurityDecisionClient.class))
              .isInstanceOf(StubSecurityDecisionClient.class);
          assertThat(context.getBean(IdentityClient.class)).isInstanceOf(StubIdentityClient.class);
          assertThat(context).doesNotHaveBean(ServiceTokenProvider.class);
        });
  }

  @Test
  void exposesRealClientsAndServiceIdentityInRestMode() {
    runner
        .withPropertyValues(
            "app.integration.security.mode=rest",
            "app.integration.identity.mode=rest",
            "app.integration.security.base-url=https://security.local",
            "app.integration.identity.base-url=https://identity.local")
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context.getBean(SecurityDecisionClient.class))
                  .isInstanceOf(RestSecurityDecisionClient.class);
              assertThat(context.getBean(IdentityClient.class))
                  .isInstanceOf(RestIdentityClient.class);
              assertThat(context.getBean(ServiceTokenProvider.class))
                  .isInstanceOf(ClientCredentialsTokenProvider.class);
            });
  }
}
