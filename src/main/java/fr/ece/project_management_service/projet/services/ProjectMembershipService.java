package fr.ece.project_management_service.projet.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.projet.dtos.request.ProjectMemberAddRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectMembershipUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectMembershipResponse;
import java.util.UUID;

/** Contrat de gestion des membres d'un projet (adhésions projet — PMS-PRJ-006). */
public interface ProjectMembershipService {

  /** Liste les membres d'un projet (créateur ou membre actif). */
  PageResponse<ProjectMembershipResponse> list(
      UUID projectId, Integer page, Integer size, String sort);

  /** Ajoute (ou réactive) un membre au projet (créateur — PMS-PRJ-006). */
  ProjectMembershipResponse add(UUID projectId, ProjectMemberAddRequest request);

  /** Met à jour le rôle / statut d'un membre (créateur — PMS-PRJ-006). */
  ProjectMembershipResponse update(
      UUID projectId, UUID membershipId, ProjectMembershipUpdateRequest request);

  /** Retire un membre du projet (créateur — PMS-PRJ-006). */
  void remove(UUID projectId, UUID membershipId);
}
