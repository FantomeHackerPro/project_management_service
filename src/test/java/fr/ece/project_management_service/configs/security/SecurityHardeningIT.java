package fr.ece.project_management_service.configs.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ece.project_management_service.support.AbstractPostgresIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Durcissement du transport et de la surface HTTP (SEC-004 / SEC-012 / SEC-015) : en-têtes de
 * sécurité sur canal sécurisé et CORS restreint aux origines explicitement autorisées.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
      "app.security.cors.allowed-origins=https://app.example.com",
      "app.security.require-https=false"
    })
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityHardeningIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void securityHeadersArePresentOnSecureRequests() throws Exception {
    mockMvc
        .perform(get("/actuator/health").secure(true))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Content-Type-Options", "nosniff"))
        .andExpect(header().string("Referrer-Policy", "no-referrer"))
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().doesNotExist("X-Powered-By"))
        .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")))
        .andExpect(
            header().string("Strict-Transport-Security", containsString("includeSubDomains")));
  }

  @Test
  void responsesAreNotCacheable() throws Exception {
    mockMvc
        .perform(get("/actuator/health").secure(true))
        .andExpect(header().string("Cache-Control", containsString("no-store")));
  }

  @Test
  void preflightFromAllowedOriginIsAccepted() throws Exception {
    mockMvc
        .perform(
            options("/api/v1/organizations")
                .header(HttpHeaders.ORIGIN, "https://app.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isOk())
        .andExpect(
            header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.example.com"));
  }

  @Test
  void preflightFromDisallowedOriginIsRejected() throws Exception {
    mockMvc
        .perform(
            options("/api/v1/organizations")
                .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isForbidden())
        .andExpect(
            header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, not(containsString("evil"))));
  }
}
