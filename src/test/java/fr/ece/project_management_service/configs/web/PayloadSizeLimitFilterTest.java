package fr.ece.project_management_service.configs.web;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.configs.properties.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/** Rejet des corps de requête surdimensionnés en 413 (plan L1 / BP-020). */
class PayloadSizeLimitFilterTest {

  private static final long MAX = 10L;

  private final PayloadSizeLimitFilter filter =
      new PayloadSizeLimitFilter(
          new AppProperties(null, null, new AppProperties.Payload(MAX)), new ObjectMapper());

  @Test
  void rejectsOversizedPayloadWith413AndApiError() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/things");
    request.setContent(new byte[64]);
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(413);
    assertThat(response.getContentAsString()).contains("PAYLOAD_TOO_LARGE");
    assertThat(chain.getRequest()).isNull();
  }

  @Test
  void allowsPayloadWithinLimit() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/things");
    request.setContent(new byte[(int) MAX]);
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(chain.getRequest()).isNotNull();
  }
}
