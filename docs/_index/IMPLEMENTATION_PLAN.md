# IMPLEMENTATION_PLAN — Plan d'implémentation par lots

> PHASE 1 — Plan. Ordre d'implémentation proposé, découpé en **6 lots**. Chaque lot précise :
> modules, migrations Flyway, endpoints, exigences couvertes et **critères de « terminé » (DoD)**.
>
> **Règle de progression (PROMPT PHASE 2)** : un **module à la fois**. Pour chaque module :
> 1. implémenter ; 2. exécuter **build + Spotless + tests + JaCoCo** jusqu'au vert ;
> 3. mettre à jour `TRACEABILITY.md` ; 4. **attendre l'accord** avant le module suivant (sauf « enchaîne »).
>
> **Portes qualité transverses (à chaque module)** :
> - `.\mvnw.cmd verify` **vert** = compilation + tests (unitaires + Testcontainers) + `spotless:check` + rapport JaCoCo ;
> - aucun secret en dur ; aucune entité exposée ; `@Transactional` sur les providers uniquement ;
> - aucune logique du **moteur de simulation** (CON-006).
>
> **Conventions** : package racine `fr.ece.project_management_service` ; base `project_db` ;
> préfixe API `/api/v1` ; migrations `db/migration/V<n>__<lot>.sql`.

---

## 0. Vue d'ensemble des lots

| Lot | Thème | Modules | Migrations | Dépend de |
|---|---|---|---|---|
| **L1** | Fondations | `configs`, `common`, `enums` (minimal) | `V1__foundation.sql` | — |
| **L2** | Organisation & projets | `organisation`, `projet`, `audit`, `integration` | `V2__organisation.sql`, `V3__projet.sql`, `V4__audit.sql` | L1 |
| **L3** | Planification | `wbs`, `planification` | `V5__wbs.sql`, `V6__planification.sql` | L2 |
| **L4** | Ressources & finances | `ressource`, `finance` | `V7__ressource.sql`, `V8__finance.sql` | L3 |
| **L5** | Exécution & reporting | `execution`, `reporting` | `V9__execution.sql` | L4 |
| **L6** | Durcissement | transverse (tous modules) | — (durcissement) | L5 |

> **Numérotation des migrations (résolu)** : la numérotation initialement « par lot » (`audit` = `V9`)
> a été remplacée par un ordre **séquentiel de construction** (`V1` socle, `V2` organisation,
> `V3` projet, `V4` audit, `V5` wbs, `V6` planification, `V7` ressource, `V8` finance, `V9` execution)
> afin d'éviter les trous et de respecter l'ordre d'application Flyway. Voir OQ-030 et
> `TRACEABILITY.md` §10 (les réajustements y sont tracés module par module).

---

## 1. Lot 1 — Fondations

**Objectif** : socle technique non métier, service démarrable, sécurité JWT opérationnelle, erreurs
uniformes, observabilité.

- **Modules** :
  - `configs` : `security` (Resource Server JWT, `SecurityConfig`, `RestAuthenticationEntryPoint` 401,
    `RestAccessDeniedHandler` 403, CORS, `JwtProperties`), `error` (`GlobalExceptionHandler`, `ApiError`,
    `ErrorCode`), `web` (`CorrelationIdFilter`, `PayloadSizeLimitFilter`, `PageResponse`, `PagingSupport`),
    `openapi` (`OpenApiConfig`), `properties` (propriétés typées), persistance (datasource/JPA/Flyway),
    observabilité (Actuator/Micrometer), `logging` (`CorrelationId`).
  - `common` : exceptions métier transverses.
  - `enums` : énumérations partagées minimales (à étendre aux lots suivants).
- **Migrations** : `V1__foundation.sql` — extensions (`pgcrypto`), conventions, éventuelle table technique.
- **Endpoints** : aucun endpoint métier. Exposés : `/actuator/health|liveness|readiness|metrics|info`,
  `/v3/api-docs`, `/swagger-ui.html`.
- **Exigences** : PMS-NFR-002/003/004/008 ; KCB-001..004, KCB-010..013 ;
  SEC-001..015, SEC-022 ; BP-003/007/010..014/016/018/020/021/022/026/036..043 ; ARC-001/002/015 ;
  CON-001/002.
- **DoD** : **(atteint — voir `TRACEABILITY.md` §1)**
  - [x] `SpringBootTest` de contexte **vert** ; application démarrable en profil `local`.
  - [x] JWT validé localement : signature JWKS, `issuer`, `audience`, `expiration`, algo imposé (`none` refusé).
  - [x] 401 JSON sans jeton / jeton invalide / expiré / mauvaise audience ; 403 JSON si droit insuffisant.
  - [x] Token Google refusé (401) ; mécanisme applicatif sans token/secret dans les logs
        (masquage transverse des logs encore ouvert — OQ-032 / RULES_CHECKLIST R-SEC-10).
  - [x] Format d'erreur unique + `correlationId` propagé ; 413 si payload surdimensionné.
  - [x] `/actuator/health` inclut le check PostgreSQL ; OpenAPI accessible.
  - [x] `FlywayMigrationIT` vert sur base vierge (Testcontainers).
  - [x] `mvnw.cmd verify` **vert** (Spotless + JaCoCo).

## 2. Lot 2 — Organisation & projets

**Objectif** : cycle de vie organisations/projets, adhésions, délégation via décision Security,
audit des opérations sensibles.

- **Modules** :
  - `organisation` : `Organization`, `OrganizationInvitation`, `OrganizationMembership`,
    `OrganizationPermissionGrant` + services + DTOs + mappers + `*RestController`.
  - `projet` : `Project`, `ProjectMembership` + services + DTOs + mappers + `ProjectRestController`.
  - `audit` : `AuditRecord`, `AuditService` (interface de publication) + endpoint de lecture.
  - `integration` : `SecurityDecisionClient` (décision ALLOW/DENY), `IdentityClient` (statut ASPEN),
    **interfaces + implémentations REST + stubs documentés** ; Resilience4j (timeout/retry/circuit breaker) ;
    Client Credentials sortant.
- **Migrations** : `V2__organisation.sql`, `V3__projet.sql`, `V9__audit.sql`.
- **Endpoints** :
  - `/api/v1/organizations` (`POST`,`GET`, `GET/PUT /{id}`) ;
    `/organizations/{id}/invitations` (`POST`,`GET`, `POST /{invitationId}/accept|decline`) ;
    `/organizations/{id}/members` (list, ajout, statut, retrait) ;
    `/organizations/{id}/permissions` (attribution Admin — Owner-only).
  - `/api/v1/projects` (`POST`,`GET`, `GET/PUT/DELETE /{id}`, `POST /{id}/archive|restore`) ;
    `/projects/{id}/members` (list, ajout, rôle, retrait).
  - `/api/v1/projects/{id}/audit` (`GET`).
- **Exigences** : PMS-ORG-001..008, PMS-PRJ-001..007, PMS-NFR-001/006 ;
  SEC-016..023 ; KCB-006/009/014 ; CON-003/005/007/008 ; BP-015/024/025/028/040.
- **DoD** :
  - [ ] Cycle de vie organisation : création + Owner, invitations (état/échéance/trace), accept/refuse.
  - [ ] Attribution Admin **explicite** ; **aucun** privilège implicite ; Owner-only refusé aux non-Owner.
  - [ ] Accès **Owner préservé** sur ses projets malgré délégation.
  - [ ] Adhésions organisation **distinctes** des adhésions projet.
  - [ ] **Décision Security** appliquée ; **fail closed** (indisponibilité/timeout → refus).
  - [ ] Statut compte ASPEN vérifié (stub tant que contrat non validé).
  - [ ] **Isolation** prouvée : tests négatifs inter-organisation, inter-projet, IDOR.
  - [ ] Opérations sensibles **auditées** (création/suppression projet, changement d'adhésion, délégation).
  - [ ] `mvnw.cmd verify` **vert**.

## 3. Lot 3 — Planification

**Objectif** : WBS, activités/jalons, dépendances, calendriers, contraintes, baselines.

- **Modules** :
  - `wbs` : `WorkItem`, `Milestone` + services + DTOs + mappers + contrôleurs.
  - `planification` : `Dependency`, `Calendar`, `CalendarException`, `Constraint`, `Baseline`, `BaselineItem`
    + `SchedulingService` (derrière `SchedulingStrategy` remplaçable).
- **Migrations** : `V4__wbs.sql`, `V5__planification.sql`.
- **Endpoints** : `/projects/{projectId}/work-items` (CRUD + `/{id}/move`) ;
  `/projects/{projectId}/dependencies` (CRUD) ; `/projects/{projectId}/calendars`
  (+ `/{id}/exceptions`) ; `/projects/{projectId}/constraints` ; `/projects/{projectId}/baselines`
  (`POST`, list, `POST /{id}/approve`).
- **Exigences** : PMS-WBS-001..005, PMS-PLAN-001..010 ; CON-004 ; BP-024/026.
- **DoD** :
  - [ ] Hiérarchie WBS cohérente ; **cycle hiérarchique interdit** (test négatif).
  - [ ] Dépendances **FS/SS/FF/SF** persistées/restitulées ; **cycle de dépendances interdit**.
  - [ ] 3 catégories de calendriers + exceptions prises en compte.
  - [ ] Contraintes de dates validées ; recalcul de dates **cohérent** (stratégie provisoire documentée).
  - [ ] **Baselines multiples** approuvées, identifiables (avec items figés).
  - [ ] `mvnw.cmd verify` **vert**.

## 4. Lot 4 — Ressources & finances

**Objectif** : ressources et affectations, conflits de charge, budgets et coûts.

- **Modules** :
  - `ressource` : `Resource`, `ResourceAssignment`, `OverloadException` + `LoadConflictService`.
  - `finance` : `Budget`, `CostRecord` + `CostService`, `BudgetVarianceService`.
- **Migrations** : `V6__ressource.sql`, `V7__finance.sql`.
- **Endpoints** : `/projects/{projectId}/resources` (CRUD) ; `/resources/{id}/assignments` ;
  `/projects/{projectId}/resource-conflicts` ; `POST /projects/{projectId}/overload-exceptions` ;
  `/projects/{projectId}/budgets` (CRUD) ; `/projects/{projectId}/costs` ;
  `/projects/{projectId}/budget-vs-actual`.
- **Exigences** : PMS-RES-001..006, PMS-FIN-001..005 ; CON-004 ; BP-024/025.
- **DoD** :
  - [ ] Ressources rattachées au périmètre ; disponibilité prise en compte.
  - [ ] **Détection** de surcharge/conflit ; **suggestions sans mutation** (jamais appliquées automatiquement).
  - [ ] **Exception de surcharge** soumise à permission **et auditée**.
  - [ ] **Budgets multiples** par projet ; montants planifiés/réalisés historisés ; **écart** calculé.
  - [ ] Règles devise/précision/arrondi **documentées** (défaut derrière `MoneyRoundingPolicy`).
  - [ ] `mvnw.cmd verify` **vert**.

## 5. Lot 5 — Exécution & reporting

**Objectif** : suivi d'avancement, écarts, indicateurs, vues et exports.

- **Modules** :
  - `execution` : `ExecutionUpdate` + `ExecutionUpdateService`, `ProgressService` (`ProgressStrategy`), `VarianceService`.
  - `reporting` : `DashboardService`, `ScheduleViewService`, `ExportService` (`Exporter`).
- **Migrations** : `V8__execution.sql`.
- **Endpoints** : `/projects/{projectId}/execution-updates` (`POST`, list) ;
  `/projects/{projectId}/variances` ; `/projects/{projectId}/reports` (indicateurs) ;
  `/reports/schedule`, `/reports/progress` ; `/reports/export`.
- **Exigences** : PMS-EXEC-001..005, PMS-REP-001..005 ; PMS-NFR-001 ; CON-004/006 ; BP-013/024.
- **DoD** :
  - [ ] Transitions d'état **contrôlées** (valides/invalides).
  - [ ] Données **réelles distinctes** des planifiées ; historique des mises à jour conservé.
  - [ ] Progression parente **hybride** (stratégie provisoire documentée).
  - [ ] **Écarts** planifié/réel (dates, durée, coûts) consultables.
  - [ ] Indicateurs respectant le **périmètre d'accès** ; **filtres non contournants**.
  - [ ] Export (CSV/JSON par défaut) ; traçabilité de partage **désactivée par défaut**.
  - [ ] **Absence de logique de simulation** (revue + `grep`).
  - [ ] `mvnw.cmd verify` **vert**.

## 6. Lot 6 — Durcissement

**Objectif** : sécurité, performance, exploitation et qualité finales.

- **Modules** : transverse (retouches dans tous les modules + `configs`).
- **Migrations** : aucune (sauf index/contraintes additionnels identifiés).
- **Exigences** : SEC-012/015 ; PMS-NFR-001/005/007/009 ; BP-024/025/044/047/048 ; CON-006/007.
- **DoD** :
  - [ ] **TLS** exigé hors local ; en-têtes de sécurité (HSTS, `X-Content-Type-Options`, …).
  - [ ] CORS restreint validé ; scan de dépendances/secrets.
  - [ ] Revue **N+1** + index (`EXPLAIN`) sur requêtes critiques ; pagination bornée partout.
  - [ ] Couverture JaCoCo **rapportée** (indicateur, sans objectif chiffré) ; pyramide de tests respectée.
  - [ ] Documentation finale (module + OpenAPI) à jour ; `TRACEABILITY.md` complet.
  - [ ] **Vérification finale** : aucune occurrence du moteur de simulation, aucune entité exposée,
        aucun secret en dur, aucune FK/jointure interservices.
  - [ ] `mvnw.cmd verify` **vert**.

---

## 7. Ordre d'exécution et points d'arbitrage

- **Séquence** : L1 → L2 → L3 → L4 → L5 → L6 (dépendances strictes respectées).
- **Dans chaque lot** : un module à la fois, **DoD** coché, `TRACEABILITY.md` mis à jour, puis **attente d'accord**.
- **Points d'arbitrage** (voir `OPEN_QUESTIONS.md`) pouvant affecter le plan :
  - OQ-021 (Resource Server, pas d'émission JWT) — décision structurante pour L1.
  - OQ-022 (REST uniquement, pas de contrôleurs `web`) — L1+.
  - OQ-006/OQ-009 (algorithmes de dates et progression) — L3/L5, derrière stratégies.
  - OQ-014/OQ-015 (audience/claims) — L1/L2.
  - OQ-030 (tables dérivées) — L2/L3/L4.

## 8. Portes qualité — rappel (global)

| Porte | Commande / preuve |
|---|---|
| Compilation | `.\mvnw.cmd -DskipTests compile` |
| Formatage | `.\mvnw.cmd spotless:check` (échec = build rouge) |
| Tests | `.\mvnw.cmd test` (unitaires + Testcontainers) |
| Couverture | `.\mvnw.cmd verify` → rapport JaCoCo |
| **Porte unique** | `.\mvnw.cmd verify` **vert** avant de déclarer un module terminé |
