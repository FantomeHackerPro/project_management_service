package fr.ece.project_management_service.organisation.repository;

import fr.ece.project_management_service.organisation.entities.OrganizationPermissionGrant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès aux permissions Admin explicites (PMS-ORG-006).
 *
 * <p>Aucun privilège n'est implicite : l'octroi d'une permission est matérialisé par une ligne, sa
 * révocation par une suppression.
 */
public interface OrganizationPermissionGrantRepository
    extends JpaRepository<OrganizationPermissionGrant, UUID> {

  Optional<OrganizationPermissionGrant> findByIdAndOrganizationId(UUID id, UUID organizationId);

  Page<OrganizationPermissionGrant> findByOrganizationId(UUID organizationId, Pageable pageable);

  boolean existsByOrganizationIdAndAdminUserIdAndPermissionCode(
      UUID organizationId, String adminUserId, String permissionCode);
}
