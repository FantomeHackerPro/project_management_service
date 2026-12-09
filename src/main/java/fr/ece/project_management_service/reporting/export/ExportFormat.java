package fr.ece.project_management_service.reporting.export;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import java.util.Locale;

/**
 * Formats d'export retenus par défaut (OQ-010).
 *
 * <p>Formats ouverts et portables : {@link #CSV} (par défaut) et {@link #JSON}. De nouveaux formats
 * pourront être ajoutés en implémentant {@link Exporter}, sans modifier l'orchestration.
 */
public enum ExportFormat {
  CSV,
  JSON;

  /**
   * Résout un format à partir d'un paramètre brut, insensible à la casse ; {@link #CSV} par défaut
   * lorsque le paramètre est absent.
   *
   * @throws BusinessRuleViolationException (422) si le format demandé n'est pas pris en charge
   */
  public static ExportFormat fromNullable(String value) {
    if (value == null || value.isBlank()) {
      return CSV;
    }
    try {
      return valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new BusinessRuleViolationException("Format d'export non pris en charge : " + value);
    }
  }
}
