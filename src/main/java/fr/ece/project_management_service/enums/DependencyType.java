package fr.ece.project_management_service.enums;

/**
 * Type de dépendance entre activités (table {@code dependency}).
 *
 * <p>Valeurs <strong>fixées par le PRD</strong> (PMS-PLAN-002/003) : Finish-to-Start,
 * Start-to-Start, Finish-to-Finish, Start-to-Finish.
 */
public enum DependencyType {
  /** Finish-to-Start : le successeur démarre après la fin du prédécesseur. */
  FS,
  /** Start-to-Start : le successeur démarre avec le prédécesseur. */
  SS,
  /** Finish-to-Finish : le successeur finit avec le prédécesseur. */
  FF,
  /** Start-to-Finish : le successeur finit quand le prédécesseur démarre. */
  SF
}
