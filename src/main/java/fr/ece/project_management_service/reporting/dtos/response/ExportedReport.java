package fr.ece.project_management_service.reporting.dtos.response;

/**
 * Résultat d'un export (PMS-REP-004/005).
 *
 * @param filename nom de fichier proposé (téléchargement)
 * @param contentType type MIME du contenu produit
 * @param content contenu sérialisé du rapport
 * @param externalSharingEnabled état du partage externe (désactivé par défaut — OQ-010)
 */
public record ExportedReport(
    String filename, String contentType, byte[] content, boolean externalSharingEnabled) {}
