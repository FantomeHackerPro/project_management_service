package fr.ece.project_management_service.organisation.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.InvitationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Invitation d'un utilisateur à rejoindre une organisation (PMS-ORG-003/004).
 *
 * <p>L'invitation porte un état ({@link InvitationStatus}), une échéance ({@code expires_at}) et
 * une trace de création ({@code invited_by_user_id}, {@code token_reference}). Le jeton en clair
 * n'est jamais persisté : seule son empreinte ({@code token_reference}) l'est (SEC-014).
 */
@Getter
@Setter
@Entity
@Table(name = "organization_invitation")
public class OrganizationInvitation extends AbstractAuditedEntity {

  @Column(name = "organization_id", nullable = false)
  private UUID organizationId;

  @Column(name = "invitee_user_id", nullable = false, length = 255)
  private String inviteeUserId;

  @Column(name = "invitee_email", length = 320)
  private String inviteeEmail;

  @Column(name = "invited_by_user_id", nullable = false, length = 255)
  private String invitedByUserId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private InvitationStatus status;

  /** Empreinte du jeton d'invitation (jamais le jeton en clair). */
  @Column(name = "token_reference", nullable = false, length = 255)
  private String tokenReference;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;
}
