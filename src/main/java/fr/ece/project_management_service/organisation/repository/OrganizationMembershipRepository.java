package fr.ece.project_management_service.organisation.repository;

import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès aux adhésions d'organisation (PMS-ORG-005).
 *
 * <p>Les adhésions sont <strong>distinctes</strong> des adhésions projet (CON-003). Le retrait d'un
 * membre passe par le statut {@code REMOVED} (pas de suppression physique) afin de préserver
 * l'historique et de rester compatible avec la contrainte d'unicité {@code (organization_id,
 * user_id)} en base.
 */
public interface OrganizationMembershipRepository
    extends JpaRepository<OrganizationMembership, UUID> {

  Optional<OrganizationMembership> findByIdAndOrganizationId(UUID id, UUID organizationId);

  Optional<OrganizationMembership> findByOrganizationIdAndUserId(
      UUID organizationId, String userId);

  Page<OrganizationMembership> findByOrganizationId(UUID organizationId, Pageable pageable);

  boolean existsByOrganizationIdAndUserIdAndStatus(
      UUID organizationId, String userId, MembershipStatus status);
}
