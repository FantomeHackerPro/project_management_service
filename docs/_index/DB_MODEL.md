# DB_MODEL — Modèle relationnel du Project Management Service (PMS)

> PHASE 0 — Indexation. Modèle relationnel **dérivé du PRD PMS §9** (modèle conceptuel) enrichi des
> contraintes, index et colonnes d'audit imposés par les règles transverses (BP-022..028).
>
> Base dédiée : **`project_db`** (PostgreSQL). Migrations **Flyway** versionnées.
> **Aucune clé étrangère SQL ne pointe vers la base Identity/Keycloak** : les références utilisateur
> sont des **identifiants externes stables** (chaînes) gérés par contrats API (PMS §9, PMS-NFR-009).
> **Aucune jointure interservices.**
>
> Légende types : `uuid` (identifiant technique), `varchar(n)`, `text`, `numeric(p,s)`, `boolean`,
> `timestamptz`, `date`, `int`, `jsonb`.
>
> Colonnes **techniques standard** présentes sur chaque table métier (sauf mention contraire) :
> - `id uuid PK` (généré, ex. `gen_random_uuid()` via `pgcrypto`) ;
> - `created_at timestamptz NOT NULL`, `updated_at timestamptz NOT NULL` ;
> - `created_by varchar(255)`, `updated_by varchar(255)` (identifiant externe ASPEN, **sans FK**) ;
> - `version bigint NOT NULL DEFAULT 0` (verrouillage optimiste `@Version`, BP-028) ;
> - `deleted_at timestamptz` (suppression logique, BP-027) **lorsque l'historique est requis**.

---

## 1. Conventions générales

- **Identifiants** : `uuid` pour les clés primaires techniques ; les **références utilisateur**
  (`owner_user_id`, `created_by`, `user_id`, …) sont des `varchar(255)` externes — jamais de FK vers Identity.
- **Intégrité** : FK internes au PMS (`ON DELETE RESTRICT` par défaut ; `ON DELETE CASCADE` seulement
  pour les compositions strictes, à décider par table et documenté dans la migration).
- **Unicité** : toute règle d'unicité métier est portée par une contrainte en base **et** la validation applicative (BP-026).
- **Index** : sur toutes les colonnes de filtre/jointure/tri (BP-025). Les FK sont indexées.
- **Audit** : colonnes standards ci-dessus + table `audit_record` pour les opérations sensibles (CON-005).

## 2. Tables (vue d'ensemble)

| Module | Table | Rôle | Migration (réelle) |
|---|---|---|---|
| organisation | `organization` | Organisation | `V2__organisation.sql` |
| organisation | `organization_invitation` | Invitation à rejoindre une organisation | `V2__organisation.sql` |
| organisation | `organization_membership` | Adhésion d'un utilisateur à une organisation | `V2__organisation.sql` |
| organisation | `organization_permission_grant` | Permission explicite attribuée à un Admin | `V2__organisation.sql` |
| projet | `project` | Projet | `V3__projet.sql` |
| projet | `project_membership` | Adhésion/rôle d'un utilisateur à un projet | `V3__projet.sql` |
| audit | `audit_record` | Journal des opérations sensibles | `V4__audit.sql` |
| wbs | `work_item` | Élément WBS (activité/tâche/sous-tâche) | `V5__wbs.sql` |
| wbs | `milestone` | Jalon | `V5__wbs.sql` |
| planification | `dependency` | Dépendance FS/SS/FF/SF entre activités | `V6__planification.sql` |
| planification | `calendar` | Calendrier (projet/équipe/ressource) | `V6__planification.sql` |
| planification | `calendar_exception` | Exception de calendrier | `V6__planification.sql` |
| planification | `constraint` | Contrainte de dates (table `date_constraint` — `constraint` est un mot réservé SQL) | `V6__planification.sql` |
| planification | `baseline` | Référence de planification approuvée | `V6__planification.sql` |
| planification | `baseline_item` | Données figées d'un élément de baseline | `V6__planification.sql` |
| ressource | `resource` | Ressource de projet | `V7__ressource.sql` |
| ressource | `resource_assignment` | Affectation ressource ↔ activité | `V7__ressource.sql` |
| ressource | `overload_exception` | Exception de surcharge autorisée et auditée | `V7__ressource.sql` |
| finance | `budget` | Enveloppe budgétaire d'un projet | `V8__finance.sql` |
| finance | `cost_record` | Coût planifié/réalisé | `V8__finance.sql` |
| execution | `execution_update` | Mise à jour d'avancement / exécution | `V9__execution.sql` |

> Total : **21 tables** métier + extensions (`pgcrypto`). Ces tables couvrent le modèle conceptuel
> §9 et les besoins dérivés (permissions Admin, items de baseline, exceptions de surcharge).
>
> **Numérotation Flyway = ordre de construction** (et non l'ordre du modèle conceptuel §9) : `V1`
> socle, `V2` organisation, `V3` projet, `V4` audit, `V5` wbs, `V6` planification, `V7` ressource,
> `V8` finance, `V9` execution. Cette colonne reflète la numérotation **réellement** appliquée
> (cf. journal `TRACEABILITY.md` §10 pour le détail des réajustements).

## 3. Détail des tables

### 3.1 `organization` (module organisation)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| name | varchar(200) | NOT NULL |
| description | text | |
| status | varchar(32) | NOT NULL (enum `OrganizationStatus`) |
| owner_user_id | varchar(255) | NOT NULL — **identifiant externe ASPEN**, sans FK |
| *(colonnes techniques)* | | created_at/updated_at/created_by/updated_by/version/deleted_at |

- **Index** : `idx_organization_owner` (`owner_user_id`), `idx_organization_status` (`status`).
- **Contraintes** : `name` non vide ; `owner_user_id` immuable (géré applicativement).

### 3.2 `organization_invitation`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| organization_id | uuid | NOT NULL, **FK → organization(id)** |
| invitee_user_id | varchar(255) | NOT NULL (identifiant externe) |
| invitee_email | varchar(320) | (facultatif, minimisation) |
| invited_by_user_id | varchar(255) | NOT NULL |
| status | varchar(32) | NOT NULL (enum `InvitationStatus`) |
| token_reference | varchar(255) | NOT NULL — **référence/hachage** (jamais le jeton en clair) |
| expires_at | timestamptz | NOT NULL |
| *(colonnes techniques)* | | |

- **Index** : `idx_invitation_org` (`organization_id`), `idx_invitation_invitee` (`invitee_user_id`), `idx_invitation_status`.
- **Contraintes** : unicité `(organization_id, invitee_user_id, status)` pour invitations actives (à valider) ; `expires_at` > `created_at`.

### 3.3 `organization_membership`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| organization_id | uuid | NOT NULL, **FK → organization(id)** |
| user_id | varchar(255) | NOT NULL (identifiant externe ASPEN) |
| status | varchar(32) | NOT NULL (enum `MembershipStatus`) |
| joined_at | timestamptz | |
| *(colonnes techniques)* | | |

- **Index** : `idx_org_membership_org` (`organization_id`), `idx_org_membership_user` (`user_id`).
- **Contraintes** : **UNIQUE(`organization_id`, `user_id`)**.
- **Note** : adhésions organisation **distinctes** des adhésions projet (CON-003).

### 3.4 `organization_permission_grant` (dérivé : permissions Admin)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| organization_id | uuid | NOT NULL, **FK → organization(id)** |
| admin_user_id | varchar(255) | NOT NULL |
| permission_code | varchar(100) | NOT NULL |
| granted_by_user_id | varchar(255) | NOT NULL (Owner) |
| *(colonnes techniques)* | | |

- **Index** : `idx_perm_grant_org_admin` (`organization_id`, `admin_user_id`).
- **Contraintes** : **UNIQUE(`organization_id`, `admin_user_id`, `permission_code`)**.
- **Règle** : aucun privilège implicite ; liste exacte des permissions/Owner-only **à valider** (OPEN_QUESTIONS).

### 3.5 `project` (module projet)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| organization_id | uuid | NOT NULL, **FK → organization(id)** |
| creator_user_id | varchar(255) | NOT NULL — **Owner créateur** (accès préservé) |
| name | varchar(200) | NOT NULL |
| description | text | |
| status | varchar(32) | NOT NULL (enum `ProjectStatus`) |
| start_date | date | |
| end_date | date | |
| settings | jsonb | paramètres/métadonnées |
| *(colonnes techniques)* | | |

- **Index** : `idx_project_org` (`organization_id`), `idx_project_status`, `idx_project_creator` (`creator_user_id`).
- **Contraintes** : `end_date >= start_date` si les deux présents.

### 3.6 `project_membership`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| user_id | varchar(255) | NOT NULL |
| role | varchar(64) | (rôle métier éventuel) |
| status | varchar(32) | NOT NULL |
| *(colonnes techniques)* | | |

- **Index** : `idx_project_membership_project` (`project_id`), `idx_project_membership_user` (`user_id`).
- **Contraintes** : **UNIQUE(`project_id`, `user_id`)**.

### 3.7 `work_item` (module wbs)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| parent_id | uuid | **FK → work_item(id)** (auto-référence WBS), NULL pour racine |
| type | varchar(32) | NOT NULL (enum `WorkItemType` : TASK/SUBTASK/… ) |
| name | varchar(200) | NOT NULL |
| description | text | |
| duration | numeric(10,2) | durée (unités à valider) |
| planned_start | timestamptz | données planifiées |
| planned_end | timestamptz | |
| status | varchar(32) | NOT NULL |
| sort_order | int | NOT NULL — ordre dans la hiérarchie |
| *(colonnes techniques)* | | |

- **Index** : `idx_work_item_project` (`project_id`), `idx_work_item_parent` (`parent_id`), `idx_work_item_order` (`project_id`, `parent_id`, `sort_order`).
- **Contraintes** : hiérarchie sans cycle (**vérifiée applicativement** — CON-004) ; `parent_id` ≠ `id`.

### 3.8 `milestone`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| work_item_id | uuid | **FK → work_item(id)** (référence de l'élément WBS) |
| name | varchar(200) | NOT NULL |
| date | timestamptz | NOT NULL |
| *(colonnes techniques)* | | |

- **Index** : `idx_milestone_project` (`project_id`), `idx_milestone_work_item` (`work_item_id`).
- **Note** : modèle « jalon = durée nulle » vs table dédiée **à valider** (OPEN_QUESTIONS).

### 3.9 `dependency` (module planification)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| predecessor_id | uuid | NOT NULL, **FK → work_item(id)** |
| successor_id | uuid | NOT NULL, **FK → work_item(id)** |
| type | varchar(2) | NOT NULL (enum `DependencyType` : FS/SS/FF/SF) |
| lag | numeric(10,2) | décalage (défaut 0) |
| *(colonnes techniques)* | | |

- **Index** : `idx_dependency_project` (`project_id`), `idx_dependency_pred` (`predecessor_id`), `idx_dependency_succ` (`successor_id`).
- **Contraintes** : `predecessor_id` ≠ `successor_id` ; **UNIQUE(`predecessor_id`,`successor_id`,`type`)** ; **cycles interdits** (vérifié applicativement — CON-004).

### 3.10 `calendar`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| scope | varchar(32) | NOT NULL (enum `CalendarScope` : PROJECT/TEAM/RESOURCE) |
| scope_ref_id | uuid | (référence équipe/ressource selon portée) |
| timezone | varchar(64) | NOT NULL |
| working_rules | jsonb | règles de travail (jours/heures) |
| *(colonnes techniques)* | | |

- **Index** : `idx_calendar_project` (`project_id`), `idx_calendar_scope` (`project_id`, `scope`).

### 3.11 `calendar_exception`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| calendar_id | uuid | NOT NULL, **FK → calendar(id)** |
| period_start | timestamptz | NOT NULL |
| period_end | timestamptz | NOT NULL |
| type | varchar(32) | NOT NULL (règle d'exception) |
| *(colonnes techniques)* | | |

- **Index** : `idx_calendar_exception_calendar` (`calendar_id`).
- **Contraintes** : `period_end >= period_start`.

### 3.12 `constraint` (contrainte de dates)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| work_item_id | uuid | NOT NULL, **FK → work_item(id)** |
| type | varchar(32) | NOT NULL (enum `ConstraintType`) |
| constraint_date | timestamptz | NOT NULL |
| parameters | jsonb | |
| *(colonnes techniques)* | | |

- **Index** : `idx_constraint_work_item` (`work_item_id`), `idx_constraint_project` (`project_id`).

### 3.13 `baseline`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| version_label | varchar(64) | NOT NULL |
| reference_date | timestamptz | NOT NULL |
| author_user_id | varchar(255) | NOT NULL |
| status | varchar(32) | NOT NULL (DRAFT/APPROVED) |
| *(colonnes techniques)* | | |

- **Index** : `idx_baseline_project` (`project_id`), `idx_baseline_status`.
- **Contraintes** : **plusieurs baselines approuvées** possibles (CON-004) ; **UNIQUE(`project_id`,`version_label`)**.

### 3.14 `baseline_item` (données figées)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| baseline_id | uuid | NOT NULL, **FK → baseline(id)** |
| work_item_id | uuid | NOT NULL, **FK → work_item(id)** |
| frozen_data | jsonb | NOT NULL — snapshot (dates/durées/…) |
| *(colonnes techniques)* | | |

- **Index** : `idx_baseline_item_baseline` (`baseline_id`).

### 3.15 `resource` (module ressource)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| type | varchar(32) | NOT NULL (enum `ResourceType`) |
| name | varchar(200) | NOT NULL |
| capacity | numeric(10,2) | capacité |
| availability | jsonb | disponibilité |
| cost | numeric(14,2) | coût |
| calendar_id | uuid | **FK → calendar(id)** (portée ressource) |
| *(colonnes techniques)* | | |

- **Index** : `idx_resource_project` (`project_id`), `idx_resource_type`.

### 3.16 `resource_assignment`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| resource_id | uuid | NOT NULL, **FK → resource(id)** |
| work_item_id | uuid | NOT NULL, **FK → work_item(id)** |
| units | numeric(10,2) | unités de charge |
| period_start | timestamptz | |
| period_end | timestamptz | |
| cost | numeric(14,2) | |
| *(colonnes techniques)* | | |

- **Index** : `idx_assignment_resource` (`resource_id`), `idx_assignment_work_item` (`work_item_id`).
- **Contraintes** : `units > 0` ; `period_end >= period_start` si présents.

### 3.17 `overload_exception` (exception de surcharge auditée)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| resource_id | uuid | NOT NULL, **FK → resource(id)** |
| period_start | timestamptz | NOT NULL |
| period_end | timestamptz | NOT NULL |
| confirmed_by_user_id | varchar(255) | NOT NULL |
| reason | text | |
| *(colonnes techniques)* | | |

- **Index** : `idx_overload_exception_resource` (`resource_id`).
- **Règle** : création soumise à **permission** et **auditée** (CON-004).

### 3.18 `budget` (module finance)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| type | varchar(32) | NOT NULL (enum `BudgetType`) |
| currency | varchar(3) | NOT NULL (ISO 4217) |
| amount | numeric(18,2) | NOT NULL |
| period_start | date | |
| period_end | date | |
| *(colonnes techniques)* | | |

- **Index** : `idx_budget_project` (`project_id`), `idx_budget_type`.
- **Règle** : **budgets multiples** par projet ; devise/précision/arrondis **à valider** (OPEN_QUESTIONS).

### 3.19 `cost_record`

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| project_id | uuid | NOT NULL, **FK → project(id)** |
| work_item_id | uuid | **FK → work_item(id)** (nullable) |
| resource_id | uuid | **FK → resource(id)** (nullable) |
| category | varchar(64) | NOT NULL (enum `CostCategory`) |
| amount | numeric(18,2) | NOT NULL |
| planned | boolean | NOT NULL (true=planifié / false=réalisé) |
| record_date | date | NOT NULL |
| currency | varchar(3) | NOT NULL |
| source | varchar(64) | provenance |
| *(colonnes techniques)* | | |

- **Index** : `idx_cost_project` (`project_id`), `idx_cost_category`, `idx_cost_date` (`record_date`).

### 3.20 `execution_update` (module execution)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| work_item_id | uuid | NOT NULL, **FK → work_item(id)** |
| progress | numeric(5,2) | NOT NULL (0..100) |
| status | varchar(32) | NOT NULL (enum `ExecutionStatus`) |
| actual_start | timestamptz | données **réelles** |
| actual_end | timestamptz | |
| author_user_id | varchar(255) | NOT NULL |
| *(colonnes techniques)* | | |

- **Index** : `idx_execution_work_item` (`work_item_id`), `idx_execution_created` (`created_at`).
- **Contraintes** : `progress BETWEEN 0 AND 100`.
- **Règle** : données **réelles distinctes** des planifiées (CON-004) ; historique conservé (PMS-EXEC-004).
- **Interdit** : aucune notion de simulation (CON-006).

### 3.21 `audit_record` (module audit)

| Colonne | Type | Contraintes |
|---|---|---|
| id | uuid | PK |
| actor_user_id | varchar(255) | NOT NULL |
| action | varchar(64) | NOT NULL (enum `AuditAction`) |
| resource_type | varchar(64) | NOT NULL |
| resource_id | varchar(64) | |
| organization_id | uuid | (portée, sans FK obligatoire) |
| project_id | uuid | (portée) |
| correlation_id | varchar(64) | corrélation de requête |
| change_summary | jsonb | résumé des changements (sans secret) |
| occurred_at | timestamptz | NOT NULL |
| *(colonnes techniques limitées)* | | created_at |

- **Index** : `idx_audit_actor` (`actor_user_id`), `idx_audit_resource` (`resource_type`, `resource_id`), `idx_audit_occurred` (`occurred_at`).
- **Règle** : **aucun secret/token** dans `change_summary` (SEC-014, CON-005).

---

## 4. Règles transverses de persistance

- **Aucune FK vers Identity/Keycloak** ; références utilisateur = `varchar(255)` externes (PMS §9).
- **Aucune jointure interservices** ; le PMS est seul propriétaire de `project_db` (PMS §4.1).
- **`@Version`** sur les entités mutables (BP-028) — colonne `version`.
- **Suppression logique** (`deleted_at`) là où l'historique est requis ; **audit** qui/quand (BP-027).
- **Contraintes d'intégrité** en base (FK/unicité/non nul) en plus de la validation applicative (BP-026).
- **Index** sur colonnes de filtre/jointure/tri (BP-025) ; surveiller le N+1 (BP-024).
- **Extensions** : `pgcrypto` (génération `uuid`). *(Extension à acter dans la première migration.)*

## 5. Points à valider (voir OPEN_QUESTIONS.md)

- Modèle monétaire exact (devises, catégories, arrondis) — PMS-FIN-005.
- Représentation du jalon (table dédiée vs `work_item` de durée nulle) — PMS-WBS-003.
- Algorithme de dates/chemin critique et propagation — PMS-PLAN-007/009.
- Règles de charge/unités/capacité/coûts des ressources — PMS-RES-003/004.
- Statuts et transitions exactes (organisation/projet/activité) — PMS §18.2.
- Politique de suppression/archivage/purge — PMS §18.2.
- Stratégie de concurrence/verrous — PMS §18.2.
- Rétention des historiques et journaux — PMS §18.2.
