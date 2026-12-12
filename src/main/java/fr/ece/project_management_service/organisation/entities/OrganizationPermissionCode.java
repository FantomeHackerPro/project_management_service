package fr.ece.project_management_service.organisation.entities;

/**
 * Codes de permission explicite attribuables à un Admin d'organisation.
 *
 * <p>Un Admin ne dispose <strong>que</strong> des codes qui lui ont été explicitement attribués
 * (aucun privilège implicite). La liste exacte des codes et des opérations Owner-only reste
 * provisoire : ces valeurs sont destinées à être remplacées par la décision du Security Service
 * (module {@code integration}).
 *
 * <p>Énumération propre à ce module : un seul consommateur à ce stade, elle reste donc dans le
 * module ({@code organisation/entities}).
 */
public enum OrganizationPermissionCode {

  /** Gérer les adhésions : lister/ajouter/modifier/retirer des membres et gérer les invitations. */
  MANAGE_MEMBERS,

  /** Modifier les informations de l'organisation (nom, description, statut). */
  MANAGE_ORGANIZATION
}
