package fr.ece.project_management_service.organisation.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationCreateRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationResponse;
import java.util.UUID;

/**
 * Contrat de gestion des organisations.
 *
 * <p>Cette interface est également le <strong>contrat inter-modules</strong> : le module {@code
 * projet} s'y réfère pour vérifier l'appartenance d'un utilisateur à une organisation, sans jamais
 * accéder à ses repositories.
 */
public interface OrganizationService {

  /** Crée une organisation ; l'acteur authentifié en devient le Owner. */
  OrganizationResponse create(OrganizationCreateRequest request);

  /** Consulte une organisation visible par l'acteur. */
  OrganizationResponse get(UUID organizationId);

  /** Met à jour une organisation (Owner ou Admin autorisé). */
  OrganizationResponse update(UUID organizationId, OrganizationUpdateRequest request);

  /** Liste les organisations visibles par l'acteur (Owner ou membre actif). */
  PageResponse<OrganizationResponse> listVisible(Integer page, Integer size, String sort);

  /** L'utilisateur est-il Owner de l'organisation ? (contrat inter-modules). */
  boolean isOwner(UUID organizationId, String userId);

  /** L'utilisateur est-il membre actif de l'organisation ? (contrat inter-modules). */
  boolean isActiveMember(UUID organizationId, String userId);
}
