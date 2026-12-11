package fr.ece.project_management_service.configs.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Cycle de vie du décodeur JWT de production ({@link SecurityConfig#jwtDecoder}) : presence
 * obligatoire du claim {@code sub}, rotation des clés JWKS et indisponibilité du JWKS (KC-PM-001).
 *
 * <p>Aucune acceptation permissive : un jeton non vérifiable (JWKS indisponible, clé retirée) est
 * rejeté.
 */
class JwtDecoderLifecycleTest {

  private static final String ISSUER = "https://keycloak.test/realms/aspen";
  private static final String AUDIENCE = "aspen-project-api";

  @Test
  void rejectsTokenWhenSubjectClaimIsMissing() throws Exception {
    RSAKey key = newKey("kid-1");
    HttpServer server = serve(new AtomicReference<>(jwks(key)), 200);
    try {
      JwtDecoder decoder = decoderFor(server);
      String token = sign(key, claimsWithoutSubject());
      assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    } finally {
      server.stop(0);
    }
  }

  @Test
  void rejectsTokenThatIsNotYetValid() throws Exception {
    RSAKey key = newKey("kid-1");
    HttpServer server = serve(new AtomicReference<>(jwks(key)), 200);
    try {
      JwtDecoder decoder = decoderFor(server);
      // `nbf` dans le futur : le jeton n'est pas encore valide, il doit être rejeté
      // (SEC-INT-F-003).
      JWTClaimsSet claims =
          baseClaims().notBeforeTime(Date.from(Instant.now().plusSeconds(300))).build();
      assertThatThrownBy(() -> decoder.decode(sign(key, claims))).isInstanceOf(JwtException.class);
    } finally {
      server.stop(0);
    }
  }

  @Test
  void rejectsTokenWhenJwksIsUnavailable() throws Exception {
    RSAKey key = newKey("kid-1");
    // Le JWKS répond 500 : la clé ne peut pas être résolue, le jeton doit être rejeté (fail
    // closed).
    HttpServer server = serve(new AtomicReference<>(jwks(key)), 500);
    try {
      JwtDecoder decoder = decoderFor(server);
      String token = sign(key, claimsWithSubject("user-1"));
      assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    } finally {
      server.stop(0);
    }
  }

  @Test
  void followsKeyRotationAndRejectsRetiredKey() throws Exception {
    RSAKey keyA = newKey("kid-a");
    RSAKey keyB = newKey("kid-b");
    AtomicReference<byte[]> body = new AtomicReference<>(jwks(keyA));
    HttpServer server = serve(body, 200);
    try {
      JwtDecoder decoder = decoderFor(server);
      String tokenA = sign(keyA, claimsWithSubject("user-1"));

      assertThat(decoder.decode(tokenA).getSubject()).isEqualTo("user-1");

      // Rotation : le JWKS expose désormais la nouvelle clé (kid-b) uniquement.
      body.set(jwks(keyB));
      String tokenB = sign(keyB, claimsWithSubject("user-1"));
      assertThat(decoder.decode(tokenB).getSubject()).isEqualTo("user-1");

      // L'ancienne clé (retirée) ne peut plus être validée.
      assertThatThrownBy(() -> decoder.decode(tokenA)).isInstanceOf(JwtException.class);
    } finally {
      server.stop(0);
    }
  }

  private static JwtDecoder decoderFor(HttpServer server) {
    String jwkSetUri = "http://127.0.0.1:" + server.getAddress().getPort() + "/certs";
    return new SecurityConfig().jwtDecoder(new JwtProperties(ISSUER, AUDIENCE, jwkSetUri));
  }

  private static RSAKey newKey(String keyId) throws Exception {
    return new RSAKeyGenerator(2048).keyID(keyId).algorithm(JWSAlgorithm.RS256).generate();
  }

  private static byte[] jwks(RSAKey key) {
    return new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
  }

  private static HttpServer serve(AtomicReference<byte[]> body, int status) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/certs",
        exchange -> {
          byte[] payload = body.get();
          exchange.getResponseHeaders().add("Content-Type", MediaType.APPLICATION_JSON_VALUE);
          exchange.sendResponseHeaders(status, payload.length);
          try (var out = exchange.getResponseBody()) {
            out.write(payload);
          }
        });
    server.start();
    return server;
  }

  private static JWTClaimsSet claimsWithSubject(String subject) {
    return baseClaims().subject(subject).build();
  }

  private static JWTClaimsSet claimsWithoutSubject() {
    return baseClaims().build();
  }

  private static JWTClaimsSet.Builder baseClaims() {
    return new JWTClaimsSet.Builder()
        .issuer(ISSUER)
        .audience(AUDIENCE)
        .issueTime(Date.from(Instant.now()))
        .expirationTime(Date.from(Instant.now().plusSeconds(300)));
  }

  private static String sign(RSAKey key, JWTClaimsSet claims) throws Exception {
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
    jwt.sign(new RSASSASigner(key));
    return jwt.serialize();
  }
}
