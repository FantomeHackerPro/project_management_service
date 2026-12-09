package fr.ece.project_management_service.configs.error;

import fr.ece.project_management_service.configs.logging.CorrelationId;
import java.time.Instant;
import java.util.List;

/**
 * Format d'erreur unique de l'API (BP-014 / PMS-NFR-003).
 *
 * <p>Contient un code métier, un message lisible, l'identifiant de corrélation de la requête,
 * l'horodatage, le chemin de la requête et, le cas échéant, la liste des violations de champ.
 * Aucune donnée interne (stack trace, SQL, nom de classe) n'y est exposée (BP-020).
 */
public record ApiError(
    String code,
    String message,
    String correlationId,
    Instant timestamp,
    String path,
    List<FieldViolation> details) {

  /** Violation de validation d'un champ d'entrée. */
  public record FieldViolation(String field, String message) {}

  public static ApiError of(ErrorCode code, String message, String path) {
    return of(code, message, path, List.of());
  }

  public static ApiError of(
      ErrorCode code, String message, String path, List<FieldViolation> details) {
    return new ApiError(
        code.name(),
        message,
        CorrelationId.current(),
        Instant.now(),
        path,
        details == null ? List.of() : List.copyOf(details));
  }
}
