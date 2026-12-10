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
 * Maillon « statut du compte ASPEN » de la chaîne d'autorisation du module {@code wbs} (KC-PM-007 /
 * SEC-023) : un JWT valide ne suffit pas, un compte non actif (ici stub {@code INACTIVE}) est
 * refusé par un 403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(WorkItemRestControllerIT.StubJwtDecoderConfig.class)
@TestPropertySource(properties = "app.integration.identity.stub-status=INACTIVE")
class WorkItemAccountStatusChainIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void validTokenIsRejectedWith403WhenAccountIsNotActive() throws Exception {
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
