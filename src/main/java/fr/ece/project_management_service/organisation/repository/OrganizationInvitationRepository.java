package fr.ece.project_management_service.organisation.repository;

import fr.ece.project_management_service.enums.InvitationStatus;
import fr.ece.project_management_service.organisation.entities.OrganizationInvitation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux invitations d'organisation (PMS-ORG-003/004). */
public interface OrganizationInvitationRepository
    extends JpaRepository<OrganizationInvitation, UUID> {

  Optional<OrganizationInvitation> findByIdAndOrganizationId(UUID id, UUID organizationId);

  Page<OrganizationInvitation> findByOrganizationId(UUID organizationId, Pageable pageable);

  boolean existsByOrganizationIdAndInviteeUserIdAndStatus(
      UUID organizationId, String inviteeUserId, InvitationStatus status);
}
