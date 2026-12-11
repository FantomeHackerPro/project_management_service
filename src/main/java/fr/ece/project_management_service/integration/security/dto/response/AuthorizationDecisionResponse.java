package fr.ece.project_management_service.integration.security.dto.response;

/**
 * Réponse d'autorisation rendue par Security Service (PRD §6.3 / SEC-INT-F-009).
 *
 * <p>Les champs sont conservés <strong>bruts</strong> tels que reçus : seule la valeur littérale
 * {@code decision = "ALLOW"} autorise la poursuite, et son interprétation est faite explicitement
 * par {@link fr.ece.project_management_service.enums.Decision#parse(String)} (toute valeur absente,
 * inconnue ou illisible devient DENY — SEC-INT-F-008).
 *
 * <p>Les champs {@code decisionId}, {@code reasonCode}, {@code policyVersion}, {@code evaluatedAt}
 * et {@code correlationId} servent uniquement à la traçabilité : ils ne modifient jamais la
 * décision.
 *
 * @param decision décision brute rendue par Security ({@code ALLOW} ou {@code DENY})
 * @param decisionId identifiant unique de la décision, à journaliser (jamais exposé au client)
 * @param reasonCode code de raison stable (vocabulaire PRD §6.3), à journaliser
 * @param policyVersion version de politique évaluée ({@code null} au MVP)
 * @param evaluatedAt horodatage d'évaluation ISO date-time UTC
 * @param correlationId identifiant de corrélation propagé par Security
 */
public record AuthorizationDecisionResponse(
    String decision,
    String decisionId,
    String reasonCode,
    String policyVersion,
    String evaluatedAt,
    String correlationId) {}
