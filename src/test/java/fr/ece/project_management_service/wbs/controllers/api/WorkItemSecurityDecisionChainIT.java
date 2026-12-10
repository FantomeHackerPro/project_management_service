package fr.ece.project_management_service.wbs.controllers.api;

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
 * Maillon « décision Security » de la chaîne d'autorisation du module {@code wbs} (KC-PM-005 /
 * SEC-019) : un compte actif ne suffit pas, une décision Security autre que {@code ALLOW} (ici stub
 * {@code DENY}) est refusée par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(WorkItemRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.security.stub-decision=DENY")
class WorkItemSecurityDecisionChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenSecurityDecisionIsNotAllow() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/work-items", UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TASK\",\"name\":\"Item\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }
}
