package fr.ece.project_management_service.finance.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.BudgetType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Enveloppe budgétaire d'un projet (PMS-FIN-001, DB_MODEL.md §3.18).
 *
 * <p>Un projet peut porter <strong>plusieurs</strong> budgets (types distincts, périodes
 * distinctes). Le montant est normalisé selon la politique monétaire retenue ({@code
 * MoneyRoundingPolicy}, OQ-008) : devise ISO 4217, précision 2, arrondi <em>half-up</em> par
 * défaut.
 */
@Getter
@Setter
@Entity
@Table(name = "budget")
public class Budget extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private BudgetType type;

  /** Code devise ISO 4217 (3 lettres majuscules). */
  @Column(name = "currency", nullable = false, length = 3)
  private String currency;

  @Column(name = "amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;

  @Column(name = "period_start")
  private LocalDate periodStart;

  @Column(name = "period_end")
  private LocalDate periodEnd;
}
