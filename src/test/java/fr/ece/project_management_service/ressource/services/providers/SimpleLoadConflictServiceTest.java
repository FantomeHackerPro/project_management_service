package fr.ece.project_management_service.ressource.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.ressource.dtos.response.LoadConflictResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import fr.ece.project_management_service.ressource.repository.ResourceAssignmentRepository;
import fr.ece.project_management_service.ressource.repository.ResourceRepository;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Détection non destructive des conflits de charge (PMS-RES-004/005). */
@ExtendWith(MockitoExtension.class)
class SimpleLoadConflictServiceTest {

  @Mock private ResourceRepository resourceRepository;
  @Mock private ResourceAssignmentRepository assignmentRepository;
  @Mock private ResourceAuthorization authorization;

  private SimpleLoadConflictService service;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    service =
        new SimpleLoadConflictService(resourceRepository, assignmentRepository, authorization);
    projectId = UUID.randomUUID();
  }

  private Resource resourceWithCapacity(String capacity) {
    Resource resource = new Resource();
    resource.setId(UUID.randomUUID());
    resource.setProjectId(projectId);
    resource.setName("Alice");
    resource.setCapacity(capacity == null ? null : new BigDecimal(capacity));
    return resource;
  }

  private ResourceAssignment assignment(UUID resourceId, String units, Instant start, Instant end) {
    ResourceAssignment assignment = new ResourceAssignment();
    assignment.setId(UUID.randomUUID());
    assignment.setResourceId(resourceId);
    assignment.setWorkItemId(UUID.randomUUID());
    assignment.setUnits(new BigDecimal(units));
    assignment.setPeriodStart(start);
    assignment.setPeriodEnd(end);
    return assignment;
  }

  @Test
  void reportsOverloadWhenAssignedUnitsExceedCapacity() {
    Resource resource = resourceWithCapacity("10");
    Instant start = Instant.parse("2026-05-01T00:00:00Z");
    when(resourceRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(List.of(resource));
    when(assignmentRepository.findByResourceIdAndDeletedAtIsNull(resource.getId()))
        .thenReturn(
            List.of(
                assignment(resource.getId(), "6", start, start.plusSeconds(3600)),
                assignment(
                    resource.getId(), "6", start.plusSeconds(7200), start.plusSeconds(10800))));

    List<LoadConflictResponse> conflicts = service.detect(projectId);

    assertThat(conflicts).hasSize(1);
    LoadConflictResponse conflict = conflicts.get(0);
    assertThat(conflict.resourceId()).isEqualTo(resource.getId());
    assertThat(conflict.overloaded()).isTrue();
    assertThat(conflict.assignedUnits()).isEqualByComparingTo("12");
    assertThat(conflict.capacity()).isEqualByComparingTo("10");
    assertThat(conflict.periodStart()).isEqualTo(start);
    assertThat(conflict.suggestions()).isNotEmpty();
    verify(authorization).requireProjectAccess(projectId);
  }

  @Test
  void returnsEmptyWhenWithinCapacity() {
    Resource resource = resourceWithCapacity("10");
    when(resourceRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(List.of(resource));
    when(assignmentRepository.findByResourceIdAndDeletedAtIsNull(resource.getId()))
        .thenReturn(List.of(assignment(resource.getId(), "4", null, null)));

    assertThat(service.detect(projectId)).isEmpty();
  }

  @Test
  void skipsResourceWithoutCapacity() {
    Resource resource = resourceWithCapacity(null);
    when(resourceRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(List.of(resource));

    assertThat(service.detect(projectId)).isEmpty();
  }
}
