package fr.ece.project_management_service.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Base commune des entités persistées du PMS.
 *
 * <p>Porte les colonnes techniques standard imposées par le modèle relationnel (DB_MODEL.md) :
 * identifiant technique {@code uuid}, horodatages d'audit, traçabilité de l'acteur externe ({@code
 * created_by}/{@code updated_by}, sans FK vers Identity), verrouillage optimiste ({@code @Version},
 * BP-028) et suppression logique ({@code deleted_at}, BP-027).
 */
@Getter
@Setter
@MappedSuperclass
public abstract class AbstractAuditedEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "created_by", length = 255)
  private String createdBy;

  @Column(name = "updated_by", length = 255)
  private String updatedBy;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  @PrePersist
  void prePersist() {
    Instant now = Instant.now();
    if (createdAt == null) {
      createdAt = now;
    }
    updatedAt = now;
  }

  @PreUpdate
  void preUpdate() {
    updatedAt = Instant.now();
  }
}
