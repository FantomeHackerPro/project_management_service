package fr.ece.project_management_service.audit.services;

import java.util.UUID;

/**
 * Port de vérification du périmètre d'accès à la piste d'audit d'un projet.
 *
 * <p>Le module {@code audit} ne dépend que de {@code configs}/{@code common}/{@code enums} et ne
 * peut donc pas évaluer lui-même l'appartenance à un projet (ARC-016 : pas de dépendance
 * circulaire, {@code projet} publiant déjà vers {@code audit}). Ce port est <strong>implémenté par
 * le module {@code projet}</strong> (inversion de dépendance) : il exige l'existence du projet
 * (404) puis la visibilité par l'acteur (403 si hors périmètre).
 */
public interface AuditScopeVerifier {

  /** Vérifie que l'acteur peut consulter l'audit du projet, ou lève une exception (fail closed). */
  void verifyReadable(UUID projectId, String actorUserId);
}
