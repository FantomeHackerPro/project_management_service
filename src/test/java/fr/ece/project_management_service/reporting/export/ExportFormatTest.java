package fr.ece.project_management_service.reporting.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import org.junit.jupiter.api.Test;

/** Résolution du format d'export (OQ-010). */
class ExportFormatTest {

  @Test
  void defaultsToCsvWhenAbsent() {
    assertThat(ExportFormat.fromNullable(null)).isEqualTo(ExportFormat.CSV);
    assertThat(ExportFormat.fromNullable("  ")).isEqualTo(ExportFormat.CSV);
  }

  @Test
  void resolvesCaseInsensitively() {
    assertThat(ExportFormat.fromNullable("json")).isEqualTo(ExportFormat.JSON);
    assertThat(ExportFormat.fromNullable("Csv")).isEqualTo(ExportFormat.CSV);
  }

  @Test
  void rejectsUnsupportedFormatWith422() {
    assertThatThrownBy(() -> ExportFormat.fromNullable("xml"))
        .isInstanceOf(BusinessRuleViolationException.class);
  }
}
