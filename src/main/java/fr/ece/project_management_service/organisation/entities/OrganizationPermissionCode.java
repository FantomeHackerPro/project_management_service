package fr.ece.project_management_service.organisation.entities;

/**
 * Codes de permission explicite attribuables à un Admin d'organisation (PMS-ORG-006).
 *
 * <p>Un Admin ne dispose <strong>que</strong> des codes qui lui ont été explicitement attribués
 * (aucun privilège implicite — CON-003). La liste exacte des codes et des opérations Owner-only est
 * un point ouvert (<strong>OQ-001</strong>) : ces valeurs sont <strong>provisoires</strong> et
 * destinées à être remplacées par la décision du Security Service (module {@code integration}).
 *
 * <p>Énumération propre à ce module : un seul consommateur à ce stade (ARC-003), elle reste donc
 * dans le module ({@code organisation/entities}).
 */
public enum OrganizationPermissionCode {

  /** Gérer les adhésions : lister/ajouter/modifier/retirer des membres et gérer les invitations. */
  MANAGE_MEMBERS,

  /** Modifier les informations de l'organisation (nom, description, statut). */
  MANAGE_ORGANIZATION
}
