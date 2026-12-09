package fr.ece.project_management_service.configs.web;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.configs.properties.AppProperties;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Propagation et protection de l'identifiant de corrélation (BP-036). */
class CorrelationIdFilterTest {

  private static final String HEADER = "X-Correlation-Id";

  private final CorrelationIdFilter filter =
      new CorrelationIdFilter(
          new AppProperties(null, new AppProperties.CorrelationId(HEADER), null));

  @Test
  void keepsValidIncomingCorrelationId() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HEADER, "abcd1234-abcd");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getHeader(HEADER)).isEqualTo("abcd1234-abcd");
  }

  @Test
  void generatesIdWhenHeaderMissingOrInvalid() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HEADER, "bad value with spaces");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getHeader(HEADER)).isNotEqualTo("bad value with spaces");
    assertThat(response.getHeader(HEADER)).isNotBlank();
  }

  @Test
  void clearsMdcAfterRequest() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HEADER, "abcd1234-abcd");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
  }
}
