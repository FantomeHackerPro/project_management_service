package fr.ece.project_management_service.organisation.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.OrganizationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Organisation (racine du périmètre de cloisonnement — PMS-ORG-001).
 *
 * <p>Le propriétaire ({@code owner_user_id}) est un identifiant externe ASPEN, immuable : il est le
 * point d'ancrage des règles « accès Owner préservé » (CON-003 / PMS-ORG-007).
 */
@Getter
@Setter
@Entity
@Table(name = "organization")
public class Organization extends AbstractAuditedEntity {

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  @Column(name = "description", columnDefinition = "text")
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private OrganizationStatus status;

  /** Identifiant externe ASPEN du propriétaire — jamais de FK vers Identity (PMS §9). */
  @Column(name = "owner_user_id", nullable = false, length = 255, updatable = false)
  private String ownerUserId;
}
