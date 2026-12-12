package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.CalendarCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarExceptionCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.CalendarExceptionResponse;
import fr.ece.project_management_service.planification.dtos.response.CalendarResponse;
import java.util.UUID;

/**
 * Contrat de gestion des calendriers et de leurs exceptions.
 *
 * <p>Trois catégories de calendriers sont supportées (projet, équipe, ressource) ; chaque
 * calendrier peut porter des exceptions de période.
 */
public interface CalendarService {

  /** Crée un calendrier dans un projet. */
  CalendarResponse create(UUID projectId, CalendarCreateRequest request);

  /** Consulte un calendrier d'un projet. */
  CalendarResponse get(UUID projectId, UUID calendarId);

  /** Liste les calendriers d'un projet. */
  PageResponse<CalendarResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie un calendrier. */
  CalendarResponse update(UUID projectId, UUID calendarId, CalendarUpdateRequest request);

  /** Supprime logiquement un calendrier. */
  void delete(UUID projectId, UUID calendarId);

  /** Ajoute une exception de période à un calendrier. */
  CalendarExceptionResponse createException(
      UUID projectId, UUID calendarId, CalendarExceptionCreateRequest request);

  /** Liste les exceptions d'un calendrier. */
  PageResponse<CalendarExceptionResponse> listExceptions(
      UUID projectId, UUID calendarId, Integer page, Integer size, String sort);

  /** Supprime logiquement une exception de calendrier. */
  void deleteException(UUID projectId, UUID calendarId, UUID exceptionId);
}
