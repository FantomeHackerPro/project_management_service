# MODULES — Découpage modulaire du Project Management Service (PMS)

> PHASE 0 — Indexation. Découpage en **modules fonctionnels** conformément au guide Architecture
> (`DOCUMENTATION_architecture_spring_boot.md`) : organisation **par module**, pas par couche.
> Package racine retenu : **`fr.ece.project_management_service`**. Base dédiée : **`project_db`**.
>
> Chaque module précise : package, responsabilités, entités, endpoints indicatifs, services,
> dépendances inter-modules (via **interfaces service**), exigences couvertes, tests attendus.

## 0. Conventions transverses

- **Organisation par module** (ARC-001) : un package `nom_module` autonome regroupant `entities`,
  `repository`, `dtos/request`, `dtos/response`, `controllers/api`, `mapper`, `services`,
  `services/providers` (ARC-004).
- **Packages communs** (ARC-002) : `configs` (sécurité, web, OpenAPI, propriétés, persistance) et
  `enums` (énumérations partagées). Aucune logique métier dans `configs`. Un package `common`
  héberge les **exceptions métier transverses** (BP-019).
- **Pas de contrôleur `web`** : le PMS n'expose que des **API REST** sous `controllers/api`
  (préfixe `/api/v1`). Le PMS ne sert aucune vue HTML.
- **Dépendances** (ARC-012, ARC-013) : `controller → service (interface) → repository`.
  Un module n'accède **jamais** au repository d'un autre module : il passe par l'**interface service**
  de cet autre module. **Aucune dépendance circulaire** (ARC-016).
- **Contrats internes** : les interfaces `services/<Entité>Service` constituent les contrats
  inter-modules. Les appels sortants (Identity, Security) passent par le module `integration`.
- **DTO obligatoires** (BP-003, CON-002) : aucune entité JPA n'est exposée.
- **`@Transactional`** sur les **providers** uniquement (ARC-011).
- **Nommage** (ARC-014) : `<Entité>Repository`, `<Entité>CreateRequest`/`<Entité>UpdateRequest`,
  `<Entité>Response`, `<Entité>Mapper`, `<Entité>Service`, `<Entité>ServiceProvider`,
  `<Entité>RestController`.

## 1. Cartographie des modules

| Module | Package | Lot | Exigences principales | Dépend de |
|---|---|---|---|---|
| `configs` | `fr.ece.project_management_service.configs` | L1 | PMS-NFR-002/003/004/008, KCB-001..003/010/011/012/013, SEC-001..015, BP-007/014/016/018/020/036..042/047 | — |
| `enums` | `fr.ece.project_management_service.enums` | L1+ | ARC-003 | — |
| `common` | `fr.ece.project_management_service.common` | L1+ | BP-019 | — |
| `organisation` | `fr.ece.project_management_service.organisation` | L2 | PMS-ORG-001..008, PMS-PRJ-006/008 | `configs`, `common`, `enums`, `integration` |
| `projet` | `fr.ece.project_management_service.projet` | L2 | PMS-PRJ-001..007 | `configs`, `common`, `enums`, `integration`, `organisation` (interface) |
| `wbs` | `fr.ece.project_management_service.wbs` | L3 | PMS-WBS-001..005 | `configs`, `common`, `enums`, `projet` (interface) |
| `planification` | `fr.ece.project_management_service.planification` | L3 | PMS-PLAN-001..010 | `configs`, `common`, `enums`, `projet`, `wbs` (interfaces) |
| `ressource` | `fr.ece.project_management_service.ressource` | L4 | PMS-RES-001..006 | `configs`, `common`, `enums`, `projet`, `wbs`, `planification` (interfaces) |
| `finance` | `fr.ece.project_management_service.finance` | L4 | PMS-FIN-001..005 | `configs`, `common`, `enums`, `projet`, `wbs`, `ressource` (interfaces) |
| `execution` | `fr.ece.project_management_service.execution` | L5 | PMS-EXEC-001..005 | `configs`, `common`, `enums`, `projet`, `wbs`, `planification`, `ressource` (interfaces) |
| `reporting` | `fr.ece.project_management_service.reporting` | L5 | PMS-REP-001..005 | `configs`, `common`, `enums`, tous modules (lecture via interfaces) |
| `audit` | `fr.ece.project_management_service.audit` | L2+ | CON-005, PMS §11, PMS-EXEC-004, PMS-REP-005 | `configs`, `common`, `enums` |
| `integration` | `fr.ece.project_management_service.integration` | L2 | KCB-006/009/014, SEC-018..023, PMS-NFR-006, BP-040 | `configs`, `common` |

> `foundation` n'est pas un module séparé : le socle technique (erreurs, correlationId, OpenAPI,
> persistance, observabilité) est porté par les packages communs `configs`, `common` et `enums` (L1).

## 2. Modules communs

### 2.1 `configs`

- **Responsabilité** : toute la configuration transversale — `security` (SecurityConfig, Resource
  Server JWT, entry point 401, access denied 403, CORS), `error` (`@RestControllerAdvice` global,
  format d'erreur unique), `web` (pagination/tri/filtres, limite de payload), `openapi`,
  `properties` (`@ConfigurationProperties` typées), persistance (datasource/JPA/Flyway), observabilité
  (Actuator/Micrometer), corrélation (filtre `correlationId`).
- **Règle** : aucune logique métier (ARC-002).
- **Exigences** : PMS-NFR-002/003/004/008, KCB-001..003/004/010..014, SEC-001..015, BP-007/014/016/018/020/036..043.
- **Tests** : `/actuator/health` (avec check DB) ; endpoint OpenAPI disponible ; payload surdimensionné → 413 ;
  format d'erreur + correlationId ; 401/403 JSON ; config de démarrage validée.

### 2.2 `enums`

- **Responsabilité** : énumérations partagées (statuts, rôles, types). Une énum utilisée par un seul
  module reste dans `entities` du module ; déplacée ici dès qu'un second module l'utilise (ARC-003).
- **Candidats** : `OrganizationStatus`, `InvitationStatus`, `MembershipStatus`, `ProjectStatus`,
  `WorkItemType` (tâche/jalon), `DependencyType` (FS/SS/FF/SF), `CalendarScope`, `ConstraintType`,
  `ResourceType`, `BudgetType`, `CostCategory`, `ExecutionStatus`, `AuditAction`.

### 2.3 `common`

- **Responsabilité** : exceptions métier transverses (`RessourceIntrouvableException`,
  `ConflitMetierException`, `RegleMetierVioleeException`) — BP-019. Pas d'entité.
- **Tests** : mapping exception → réponse HTTP via l'advice de `configs`.

---

## 3. `organisation`

- **Package** : `fr.ece.project_management_service.organisation`
- **Entités** : `Organization`, `OrganizationInvitation`, `OrganizationMembership`.
- **Endpoints indicatifs** : `POST/GET/PUT /api/v1/organizations`,
  `/api/v1/organizations/{id}` ; `/api/v1/organizations/{id}/invitations`
  (`POST`, `GET`, `POST /{invitationId}/accept`, `/{invitationId}/decline`) ;
  `/api/v1/organizations/{id}/members` (list, ajout, changement de statut, retrait) ;
  `/api/v1/organizations/{id}/permissions` (attribution Admin ; Owner-only).
- **Services** : `OrganizationService`, `OrganizationInvitationService`, `OrganizationMembershipService`.
- **Règles clés** : Owner identifié ; permissions Admin explicites ; accès Owner préservé ;
  opérations de gouvernance Owner-only (CON-003).
- **Dépendances** : `configs`, `common`, `enums`, `integration` (décision Security).
- **Exigences** : PMS-ORG-001..008.
- **Tests** : création organisation + Owner ; invitation (état/échéance/trace) ; acceptation → adhésion
  créée ; refus → pas d'adhésion ; attribution Admin sans droits implicites ; Owner-only refusé à un Admin ;
  isolation inter-organisation (un acteur ne lit pas l'organisation d'une autre).

## 4. `projet`

- **Package** : `fr.ece.project_management_service.projet`
- **Entités** : `Project`, `ProjectMembership`.
- **Endpoints indicatifs** : `POST/GET /api/v1/projects`, `/api/v1/projects/{id}` (`GET/PUT/DELETE`),
  `POST /api/v1/projects/{id}/archive`, `POST /api/v1/projects/{id}/restore`,
  `/api/v1/projects/{id}/members` (list, ajout, rôle, retrait).
- **Services** : `ProjectService`, `ProjectMembershipService`.
- **Règles clés** : projet lié à organisation + créateur ; adhésions projet **distinctes** des adhésions
  organisation (CON-003) ; accès Owner préservé ; suppression contrôlée + auditée (CON-005).
- **Dépendances** : `configs`, `common`, `enums`, `integration`, `organisation` (interface).
- **Exigences** : PMS-PRJ-001..007 ; contribution à PMS-ORG-008.
- **Tests** : création ; listing borné au périmètre ; modification contrôlée ; archivage/restauration ;
  suppression protégée ; membres/rôles projet ; Owner préservé ; tests négatifs (projet d'une autre
  organisation, IDOR).

## 5. `wbs`

- **Package** : `fr.ece.project_management_service.wbs`
- **Entités** : `WorkItem` (activité/tâche/sous-tâche), `Milestone`.
- **Endpoints indicatifs** : `GET/POST /api/v1/projects/{projectId}/work-items`,
  `PUT/DELETE /api/v1/projects/{projectId}/work-items/{id}`, `POST .../work-items/{id}/move` ;
  jalons via `type`/`Milestone`.
- **Services** : `WorkItemService`, `MilestoneService`.
- **Règles clés** : WBS flexible, hiérarchie cohérente, **cycles hiérarchiques interdits** (CON-004),
  ordre conservé, jalon = durée nulle (modèle à valider — voir OPEN_QUESTIONS).
- **Dépendances** : `configs`, `common`, `enums`, `projet` (interface).
- **Exigences** : PMS-WBS-001..005.
- **Tests** : création/déplacement/réordonnancement/suppression ; parent-enfant ; détection de cycle
  (une activité ne peut devenir son ancêtre) ; restitution de l'ordre.

## 6. `planification`

- **Package** : `fr.ece.project_management_service.planification`
- **Entités** : `Dependency`, `Calendar`, `CalendarException`, `Constraint`, `Baseline`.
- **Endpoints indicatifs** : `/api/v1/projects/{projectId}/dependencies`,
  `/calendars`, `/calendars/{id}/exceptions`, `/constraints`, `/baselines` (`POST`, list,
  `POST /{id}/approve`).
- **Services** : `DependencyService`, `CalendarService`, `ConstraintService`, `BaselineService`,
  `SchedulingService` (calculs de dates / chemin critique — algorithmes à valider).
- **Règles clés** : dépendances **FS/SS/FF/SF** ; **cycles interdits** (CON-004) ; 3 catégories de
  calendriers (projet/équipe/ressource) ; exceptions ; contraintes de dates ; recalcul automatique ;
  ajustement manuel avec analyse d'impact ; **baselines multiples** approuvées.
- **Dépendances** : `configs`, `common`, `enums`, `projet`, `wbs` (interfaces).
- **Exigences** : PMS-PLAN-001..010.
- **Tests** : persistance/restitution des 4 types de dépendances ; rejet de cycle ; calendriers et
  exceptions ; recalcul cohérent ; chemin critique recalculable ; baselines identifiables.
- **Note** : les algorithmes exacts de calcul sont **non spécifiés** (OPEN_QUESTIONS) → implémentés
  derrière une stratégie remplaçable.

## 7. `ressource`

- **Package** : `fr.ece.project_management_service.ressource`
- **Entités** : `Resource`, `ResourceAssignment`.
- **Endpoints indicatifs** : `/api/v1/projects/{projectId}/resources`,
  `/resources/{id}/assignments`, `/projects/{projectId}/resource-conflicts`,
  `POST /projects/{projectId}/overload-exceptions`.
- **Services** : `ResourceService`, `ResourceAssignmentService`, `LoadConflictService`.
- **Règles clés** : ressources rattachées au périmètre projet ; disponibilité/calendrier ;
  **détection surcharge/conflits** ; **suggestions non appliquées sans validation** (CON-004) ;
  **exception de surcharge** soumise à permission **et auditée**.
- **Dépendances** : `configs`, `common`, `enums`, `projet`, `wbs`, `planification` (interfaces).
- **Exigences** : PMS-RES-001..006.
- **Tests** : affectations + unités ; disponibilité prise en compte ; détection de conflit ;
  suggestions sans mutation ; exception confirmée + tracée ; exception refusée sans permission.

## 8. `finance`

- **Package** : `fr.ece.project_management_service.finance`
- **Entités** : `Budget`, `CostRecord`.
- **Endpoints indicatifs** : `/api/v1/projects/{projectId}/budgets`, `/costs`,
  `/budgets/{id}` ; `/projects/{projectId}/budget-vs-actual`.
- **Services** : `BudgetService`, `CostService`, `BudgetVarianceService`.
- **Règles clés** : **budgets multiples** par projet ; montants planifiés/réalisés historisés ;
  agrégation des coûts au projet ; écarts selon règle validée ; **devise/précision/arrondis
  documentés** (CON-004).
- **Dépendances** : `configs`, `common`, `enums`, `projet`, `wbs`, `ressource` (interfaces).
- **Exigences** : PMS-FIN-001..005.
- **Tests** : budget typé/rattaché ; historisation des montants ; agrégation ; calcul d'écart ;
  règles d'arrondi (modèle monétaire **à valider** — OPEN_QUESTIONS).

## 9. `execution`

- **Package** : `fr.ece.project_management_service.execution`
- **Entités** : `ExecutionUpdate`.
- **Endpoints indicatifs** : `/api/v1/projects/{projectId}/execution-updates` (`POST`, list),
  `/projects/{projectId}/variances`.
- **Services** : `ExecutionUpdateService`, `ProgressService`, `VarianceService`.
- **Règles clés** : transitions d'état contrôlées ; **données réelles distinctes des planifiées** ;
  avancement des tâches parentes **hybride** (règle à valider) ; historique des mises à jour ;
  écarts dates/durée/coûts consultables.
- **Dépendances** : `configs`, `common`, `enums`, `projet`, `wbs`, `planification`, `ressource` (interfaces).
- **Exigences** : PMS-EXEC-001..005.
- **Tests** : transitions valides/invalides ; réelles vs planifiées ; calcul parent hybride ;
  historique ; écarts.
- **Interdit** : aucune logique de simulation (horloge simulée, Runs) — CON-006, R-SCOPE-01.

## 10. `reporting`

- **Package** : `fr.ece.project_management_service.reporting`
- **Entités** : aucune entité propre (agrégation en lecture ; éventuellement vues/projections).
- **Endpoints indicatifs** : `/api/v1/projects/{projectId}/reports` (indicateurs),
  `/reports/schedule`, `/reports/progress`, `/reports/export`.
- **Services** : `DashboardService`, `ScheduleViewService`, `ExportService`.
- **Règles clés** : indicateurs respectant le périmètre d'accès ; vues exploitables frontend ;
  **filtres ne contournant pas les autorisations** ; formats d'export **à valider** ; traçabilité des
  rapports partagés (Should).
- **Dépendances** : `configs`, `common`, `enums`, tous modules (lecture via interfaces).
- **Exigences** : PMS-REP-001..005.
- **Tests** : indicateurs scopés ; filtres non contournants ; export ; traçabilité de partage.

## 11. `audit`

- **Package** : `fr.ece.project_management_service.audit`
- **Entités** : `AuditRecord` / `ChangeRecord` (acteur, action, ressource, horodatage, corrélation,
  résumé des changements).
- **Endpoints indicatifs** : `GET /api/v1/projects/{projectId}/audit` (lecture, périmètre).
- **Services** : `AuditService` (interface `AuditEventPublisher` pour les autres modules).
- **Règles clés** : journaliser les **opérations sensibles** — création/suppression projet, changement
  d'adhésion, délégation, modification structurante de planification, dépassement budgétaire validé
  (CON-005). Aucun secret/token journalisé.
- **Dépendances** : `configs`, `common`, `enums`. **Les autres modules** publient via l'interface
  `AuditService` (pas d'accès à son repository).
- **Exigences** : CON-005, PMS-EXEC-004, PMS-REP-005, PMS §11.
- **Tests** : chaque opération sensible produit une entrée d'audit ; absence de données sensibles.

## 12. `integration` (clients REST Identity & Security)

- **Package** : `fr.ece.project_management_service.integration`
- **Contenu** : interfaces + implémentations des clients sortants — `SecurityDecisionClient`
  (décision ALLOW/DENY), `IdentityClient` (résolution identité + statut du compte ASPEN). Chaque
  interface a une **implémentation réelle** (REST + Client Credentials) **et un stub/mock documenté**
  tant que les contrats ne sont pas validés (CON-008).
- **Règles clés** : décision contextualisée (acteur, action, ressource, contexte org/projet) ;
  **fail closed** (DENY/timeout/réponse invalide → refus) ; **statut ASPEN** vérifié ; identité de
  service dédiée + **Client Credentials** + scopes minimaux ; **Resilience4j** (timeouts, retries,
  circuit breaker) ; TLS hors local ; aucun accès aux bases d'autres services.
- **Dépendances** : `configs`, `common`.
- **Exigences** : KCB-006/009/014, SEC-018..023, PMS-NFR-006, BP-040.
- **Tests** : ALLOW/DENY ; **indisponibilité → refus** ; réponse invalide → refus ; compte non actif →
  refus ; timeout/retry/circuit breaker ; absence de fuite de secret.

---

## 13. Vérification de l'absence de dépendance circulaire

Graphe (flèche = « dépend de l'interface service de ») :

```
configs  → (aucun module)
enums    → (aucun module)
common   → (aucun module)
integration → configs, common
audit    → configs, common, enums
organisation → configs, common, enums, integration
projet   → configs, common, enums, integration, organisation
wbs      → configs, common, enums, projet
planification → configs, common, enums, projet, wbs
ressource → configs, common, enums, projet, wbs, planification
finance  → configs, common, enums, projet, wbs, ressource
execution → configs, common, enums, projet, wbs, planification, ressource
reporting → configs, common, enums, + tous (lecture)
```

**Résultat** : le graphe est un **DAG** (orienté, acyclique). Les paquets communs n'appellent aucun
module. `reporting` est en bout de chaîne (lecture seule). **Aucun cycle** — conforme à ARC-016.
