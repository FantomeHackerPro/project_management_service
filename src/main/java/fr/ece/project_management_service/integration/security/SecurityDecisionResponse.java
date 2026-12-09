package fr.ece.project_management_service.integration.security;

/**
 * Réponse de Security Service (contrat non finalisé — CON-008 / OQ-002).
 *
 * @param decision décision brute renvoyée par le service ({@code ALLOW}/{@code DENY})
 * @param reason motif optionnel, à usage de journalisation (jamais exposé au client)
 */
public record SecurityDecisionResponse(String decision, String reason) {}
