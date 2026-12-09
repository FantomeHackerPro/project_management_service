package fr.ece.project_management_service.integration.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.ece.project_management_service.integration.config.IntegrationProperties;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Authentification du client technique par Client Credentials + mise en cache (SEC-020 / KCB-006).
 */
class ClientCredentialsTokenProviderTest {

  private static final String TOKEN_URI = "https://keycloak.local/realms/aspen/token";

  private RestClient.Builder builder;
  private MockRestServiceServer server;

  @BeforeEach
  void setUp() {
    builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
  }

  @Test
  void obtainsTokenWithClientCredentialsAndCachesIt() {
    server
        .expect(once(), requestTo(TOKEN_URI))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(HttpHeaders.AUTHORIZATION, Matchers.startsWith("Basic ")))
        .andExpect(content().string(Matchers.containsString("grant_type=client_credentials")))
        .andExpect(content().string(Matchers.containsString("scope=security.decide")))
        .andRespond(
            withSuccess(
                "{\"access_token\":\"abc\",\"expires_in\":300}", MediaType.APPLICATION_JSON));

    ClientCredentialsTokenProvider provider =
        new ClientCredentialsTokenProvider(
            builder.build(),
            new IntegrationProperties.ClientCredentials(
                TOKEN_URI, "pms", "secret", List.of("security.decide")));

    assertThat(provider.bearerToken()).isEqualTo("abc");
    // Deuxième appel : servi par le cache, aucune requête supplémentaire (once() l'impose).
    assertThat(provider.bearerToken()).isEqualTo("abc");
    server.verify();
  }
}
