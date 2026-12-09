package fr.ece.project_management_service.ressource.dtos.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Conflit de charge détecté sur une ressource (PMS-RES-004/005).
 *
 * <p>La détection est <strong>non destructive</strong> : elle n'applique aucune modification. Les
 * {@code suggestions} sont explicables et soumises à validation (une exception de surcharge peut
 * ensuite être confirmée explicitement — PMS-RES-006).
 *
 * @param resourceId ressource concernée
 * @param resourceName nom de la ressource (lisibilité)
 * @param periodStart début de la période concernée (peut être nul si non bornée)
 * @param periodEnd fin de la période concernée (peut être nulle si non bornée)
 * @param assignedUnits total des unités de charge affectées sur la période
 * @param capacity capacité déclarée de la ressource (peut être nulle si non renseignée)
 * @param overloaded la charge dépasse-t-elle la capacité disponible ?
 * @param suggestions pistes de résolution explicables (jamais appliquées automatiquement)
 */
public record LoadConflictResponse(
    UUID resourceId,
    String resourceName,
    Instant periodStart,
    Instant periodEnd,
    BigDecimal assignedUnits,
    BigDecimal capacity,
    boolean overloaded,
    List<String> suggestions) {}
