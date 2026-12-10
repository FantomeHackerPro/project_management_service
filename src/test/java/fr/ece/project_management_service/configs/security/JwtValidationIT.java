package fr.ece.project_management_service.configs.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import fr.ece.project_management_service.support.AbstractPostgresIT;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vérifie la validation locale des JWT par le décodeur réel de production (SEC-006/007/010/011,
 * KCB-002/003/011/012) : signature via JWKS, algorithme RS256 imposé (alg {@code none} refusé),
 * émetteur, audience et expiration.
 *
 * <p>Un JWKS de test est servi localement ; le décodeur en production (issu de {@link
 * SecurityConfig#jwtDecoder}) est utilisé tel quel, sans stub.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(JwtValidationIT.TestEndpoint.class)
class JwtValidationIT extends AbstractPostgresIT {

  private static final String ISSUER = "https://keycloak.test/realms/aspen";
  private static final String AUDIENCE = "aspen-project-api";
  private static final String KID = "test-key";

  private static final RSAKey SIGNING_KEY;
  private static final RSAKey UNKNOWN_KEY;
  private static final HttpServer JWKS_SERVER;

  static {
    try {
      SIGNING_KEY = new RSAKeyGenerator(2048).keyID(KID).algorithm(JWSAlgorithm.RS256).generate();
      UNKNOWN_KEY = new RSAKeyGenerator(2048).keyID(KID).algorithm(JWSAlgorithm.RS256).generate();
      byte[] jwks =
          new JWKSet(SIGNING_KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
      JWKS_SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      JWKS_SERVER.createContext(
          "/certs",
          exchange -> {
            exchange.getResponseHeaders().add("Content-Type", MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, jwks.length);
            try (var body = exchange.getResponseBody()) {
              body.write(jwks);
            }
          });
      JWKS_SERVER.start();
    } catch (Exception exception) {
      throw new ExceptionInInitializerError(exception);
    }
  }

  @Autowired private MockMvc mockMvc;

  @DynamicPropertySource
  static void jwtProperties(DynamicPropertyRegistry registry) {
    registry.add("app.security.jwt.issuer", () -> ISSUER);
    registry.add("app.security.jwt.audience", () -> AUDIENCE);
    registry.add(
        "app.security.jwt.jwk-set-uri",
        () -> "http://127.0.0.1:" + JWKS_SERVER.getAddress().getPort() + "/certs");
  }

  @Test
  void requestWithoutTokenIsRejectedWith401() throws Exception {
    mockMvc
        .perform(get("/api/v1/_test/ping"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void malformedTokenIsRejectedWith401() throws Exception {
    mockMvc
        .perform(get("/api/v1/_test/ping").header(HttpHeaders.AUTHORIZATION, bearer("not-a-jwt")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void validSignedTokenIsAccepted() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/_test/ping").header(HttpHeaders.AUTHORIZATION, bearer(signingToken())))
        .andExpect(status().isOk())
        .andExpect(content().string("pong"));
  }

  @Test
  void expiredTokenIsRejectedWith401() throws Exception {
    JWTClaimsSet claims =
        baseClaims().expirationTime(Date.from(Instant.now().minusSeconds(60))).build();
    mockMvc
        .perform(
            get("/api/v1/_test/ping")
                .header(HttpHeaders.AUTHORIZATION, bearer(sign(SIGNING_KEY, claims))))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void wrongAudienceIsRejectedWith401() throws Exception {
    JWTClaimsSet claims = baseClaims().audience("another-api").build();
    mockMvc
        .perform(
            get("/api/v1/_test/ping")
                .header(HttpHeaders.AUTHORIZATION, bearer(sign(SIGNING_KEY, claims))))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void wrongIssuerIsRejectedWith401() throws Exception {
    JWTClaimsSet claims = baseClaims().issuer("https://evil.example/realms/aspen").build();
    mockMvc
        .perform(
            get("/api/v1/_test/ping")
                .header(HttpHeaders.AUTHORIZATION, bearer(sign(SIGNING_KEY, claims))))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void tokenSignedWithUnknownKeyIsRejectedWith401() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/_test/ping")
                .header(HttpHeaders.AUTHORIZATION, bearer(sign(UNKNOWN_KEY, baseClaims().build()))))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void unsignedTokenWithAlgNoneIsRejectedWith401() throws Exception {
    String noneToken = new PlainJWT(baseClaims().build()).serialize();
    mockMvc
        .perform(get("/api/v1/_test/ping").header(HttpHeaders.AUTHORIZATION, bearer(noneToken)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void tokenWithoutSubjectIsRejectedWith401() throws Exception {
    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(ISSUER)
            .audience(AUDIENCE)
            .issueTime(Date.from(Instant.now()))
            .expirationTime(Date.from(Instant.now().plusSeconds(300)))
            .build();
    mockMvc
        .perform(
            get("/api/v1/_test/ping")
                .header(HttpHeaders.AUTHORIZATION, bearer(sign(SIGNING_KEY, claims))))
        .andExpect(status().isUnauthorized());
  }

  private static JWTClaimsSet.Builder baseClaims() {
    return new JWTClaimsSet.Builder()
        .issuer(ISSUER)
        .audience(AUDIENCE)
        .subject("user-1")
        .issueTime(Date.from(Instant.now()))
        .expirationTime(Date.from(Instant.now().plusSeconds(300)));
  }

  private static String signingToken() throws Exception {
    return sign(SIGNING_KEY, baseClaims().build());
  }

  private static String sign(RSAKey key, JWTClaimsSet claims) throws Exception {
    SignedJWT jwt =
        new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KID).build(), claims);
    jwt.sign(new RSASSASigner(key));
    return jwt.serialize();
  }

  private static String bearer(String token) {
    return "Bearer " + token;
  }

  /** Point d'entrée protégé de test (authentification requise). */
  @RestController
  static class TestEndpoint {

    @GetMapping("/api/v1/_test/ping")
    String ping() {
      return "pong";
    }
  }
}
