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
 * Maillon « statut du compte ASPEN » de la chaîne d'autorisation du module {@code reporting}
 * (KC-PM-007 / SEC-023) : un JWT valide ne suffit pas, un compte non actif (ici stub {@code
 * INACTIVE}) est refusé par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReportingRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.identity.stub-status=INACTIVE")
class ReportingAccountStatusChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenAccountIsNotActive() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports", UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }
}
