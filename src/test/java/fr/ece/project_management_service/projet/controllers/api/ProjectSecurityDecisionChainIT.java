package fr.ece.project_management_service.projet.controllers.api;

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
 * Maillon « décision Security » de la chaîne d'autorisation du module {@code projet} (KC-PM-005 /
 * SEC-019) : un compte actif ne suffit pas, une décision Security autre que {@code ALLOW} (ici stub
 * {@code DENY}) est refusée par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ProjectRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.security.stub-decision=DENY")
class ProjectSecurityDecisionChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenSecurityDecisionIsNotAllow() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects")
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + UUID.randomUUID() + "\",\"name\":\"Projet\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }
}
