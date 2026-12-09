package fr.ece.project_management_service.integration.auth;

import fr.ece.project_management_service.integration.config.IntegrationProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Obtient un jeton technique via le flux <strong>Client Credentials</strong> (SEC-020 / KCB-006).
 *
 * <p>Le jeton est mis en cache jusqu'à son expiration (marge de sécurité de 30 secondes). Le client
 * secret provient de la configuration externalisée (BP-041) et n'est jamais journalisé (PMS §15).
 *
 * <p>Contrat de jeton (endpoint, paramètres, réponse) provisoire : OQ-002.
 */
public class ClientCredentialsTokenProvider implements ServiceTokenProvider {

  private static final Logger LOG = LoggerFactory.getLogger(ClientCredentialsTokenProvider.class);

  private static final Duration EXPIRY_MARGIN = Duration.ofSeconds(30);
  private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

  private final RestClient restClient;
  private final IntegrationProperties.ClientCredentials properties;

  private volatile CachedToken cached;

  public ClientCredentialsTokenProvider(
      RestClient restClient, IntegrationProperties.ClientCredentials properties) {
    this.restClient = restClient;
    this.properties = properties;
  }

  @Override
  public String bearerToken() {
    CachedToken current = cached;
    if (current != null && current.isValid()) {
      return current.value();
    }
    CachedToken fresh = fetch();
    cached = fresh;
    return fresh.value();
  }

  private CachedToken fetch() {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("grant_type", "client_credentials");
    if (!properties.scopes().isEmpty()) {
      form.add("scope", String.join(" ", properties.scopes()));
    }
    Map<String, Object> body =
        restClient
            .post()
            .uri(properties.tokenUri())
            .headers(
                headers -> headers.setBasicAuth(properties.clientId(), properties.clientSecret()))
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    if (body == null) {
      throw new IllegalStateException("Réponse d'authentification technique vide.");
    }
    Object token = body.get("access_token");
    if (!(token instanceof String value) || value.isBlank()) {
      throw new IllegalStateException("Jeton d'accès technique absent de la réponse.");
    }
    Duration ttl = expiresIn(body);
    LOG.debug("Jeton technique obtenu (ttl={}s).", ttl.toSeconds());
    return new CachedToken(value, Instant.now().plus(ttl).minus(EXPIRY_MARGIN));
  }

  private static Duration expiresIn(Map<String, Object> body) {
    Object raw = body.get("expires_in");
    if (raw instanceof Number number && number.longValue() > 0) {
      return Duration.ofSeconds(number.longValue());
    }
    return DEFAULT_TTL;
  }

  private record CachedToken(String value, Instant expiresAt) {
    boolean isValid() {
      return Instant.now().isBefore(expiresAt);
    }
  }
}
