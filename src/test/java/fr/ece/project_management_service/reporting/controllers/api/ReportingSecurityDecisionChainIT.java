package fr.ece.project_management_service.reporting.controllers.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Maillon « décision Security » de la chaîne d'autorisation du module {@code reporting} (KC-PM-005
 * / SEC-019) : un compte actif ne suffit pas, une décision Security non {@code ALLOW} (ici stub
 * {@code DENY}) est refusée par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReportingRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.security.stub-decision=DENY")
class ReportingSecurityDecisionChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenSecurityDenies() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports", UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }
}
