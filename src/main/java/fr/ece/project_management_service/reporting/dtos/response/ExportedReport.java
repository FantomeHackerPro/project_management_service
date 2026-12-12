package fr.ece.project_management_service.reporting.dtos.response;

/**
 * Résultat d'un export.
 *
 * @param filename nom de fichier proposé (téléchargement)
 * @param contentType type MIME du contenu produit
 * @param content contenu sérialisé du rapport
 * @param externalSharingEnabled état du partage externe (désactivé par défaut)
 */
public record ExportedReport(
    String filename, String contentType, byte[] content, boolean externalSharingEnabled) {}
