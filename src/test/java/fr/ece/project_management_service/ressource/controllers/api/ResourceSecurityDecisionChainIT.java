package fr.ece.project_management_service.ressource.controllers.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ece.project_management_service.support.AbstractPostgresIT;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Maillon « décision Security » de la chaîne d'autorisation du module {@code ressource} (KC-PM-005
 * / SEC-019) : un compte actif ne suffit pas, une décision Security non {@code ALLOW} (ici stub
 * {@code DENY}) est refusée par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RessourceRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.security.stub-decision=DENY")
class ResourceSecurityDecisionChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenSecurityDenies() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources", UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"EQUIPMENT\",\"name\":\"Grue\",\"capacity\":5}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }
}
