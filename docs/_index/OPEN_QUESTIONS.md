# OPEN_QUESTIONS — Points ouverts et conflits à valider

> PHASE 0 — Indexation. Ce fichier recense **tous les points ouverts** (PRD PMS §18.2, PRD Keycloak §12)
> et **tous les conflits** entre documents. Pour chacun : **option par défaut retenue**,
> **justification**, **impact**, et mention **« À VALIDER »**.
>
> Règle (PROMPT) : on **ne tranche pas en silence**. On implémente le **défaut derrière une abstraction
> remplaçable** (interface, stratégie, propriété de configuration) et on **ne bloque pas**.
>
> Priorité de résolution des conflits : **PRD Keycloak Backend > PRD PMS > guides**.

---

## A. Points ouverts du PRD PMS (§18.2)

| ID | Point ouvert | Option par défaut (proposée) | Justification | Impact | Statut |
|---|---|---|---|---|---|
| OQ-001 | Matrice exhaustive des permissions et liste exacte des opérations Owner-only. | Autorisation **déléguée à Security Service** ; le PMS transmet le contexte (acteur, action, ressource, org/projet) et applique la décision. Liste Owner-only maintenue en **configuration/constante** remplaçable. **Implémentation provisoire (L2)** : `organisation` = Owner + grants Admin locaux (`OrganizationPermissionGrant`) ; `projet` = créateur/Owner uniquement (aucune table de permissions projet au modèle). | Security est l'autorité des décisions métier (PRD §4.2, SEC-018). | Module `integration` + `organisation`/`projet`. | À VALIDER |
| OQ-002 | Contrats REST/JSON Identity ↔ PMS et Security ↔ PMS, audiences, scopes, identité technique. | **Interfaces + stubs documentés** (`SecurityDecisionClient`, `IdentityClient`) ; config `issuer/audience/jwks` paramétrable. | Contrats non finalisés (CON-008). | Module `integration`, config `configs`. | À VALIDER |
| OQ-003 | Règles exactes d'invitation, expiration, réinvitation, transfert d'Owner. | Invitation avec `status`, `expires_at`, `token_reference` ; **expiration par défaut 7 jours** (propriété) ; réinvitation possible si invitation expirée/refusée ; transfert d'Owner **Owner-only** (implémenté en service désactivable). | Cohérence avec le modèle conceptuel §9 et le cycle de vie courant. | Table `organization_invitation`. | À VALIDER |
| OQ-004 | Politique de suppression : logique, archivage, restauration, purge définitive. | **Suppression logique** (`deleted_at`) par défaut ; archivage = `status=ARCHIVED` ; purge définitive **hors périmètre MVP** (opération réservée, non exposée). | BP-027 (soft delete) ; prudence sur la perte de données. | Toutes tables, module `projet`. | À VALIDER |
| OQ-005 | Détail des statuts organisation/projet/activité et transitions autorisées. | Énums avec **transitions valides codées en machine à états** dans le provider ; valeurs initiales minimales (ACTIVE/ARCHIVED, DRAFT/ACTIVE/ARCHIVED, TODO/IN_PROGRESS/DONE…). **Défaut provisoire (L2)** : création organisation et projet = `ACTIVE` ; archivage = `ARCHIVED` ; restauration projet = `ACTIVE` ; `update` peut fixer `DRAFT/ACTIVE/ARCHIVED`. | Nécessaire pour PMS-EXEC-001 (transitions contrôlées). | `enums`, services. | À VALIDER |
| OQ-006 | Algorithmes exacts de calcul des dates, contraintes, calendriers, chemin critique, propagation. | `SchedulingService` derrière une **interface/stratégie** (`SchedulingStrategy`) ; défaut = propagation en avant simple FS/SS/FF/SF avec calendriers ; documenté comme provisoire. | PMS-PLAN-007/009 ; algorithmes non spécifiés. | Module `planification`. | À VALIDER |
| OQ-007 | Règles de calcul de charge, unités, capacité, coûts des ressources. | Unités en `numeric`, capacité/coût paramétrables ; **détection** de surcharge sur la base de la capacité et de la disponibilité ; formules isolées dans un service remplaçable. | PMS-RES-003/004. | Module `ressource`. | À VALIDER |
| OQ-008 | Modèle de budgets multiples, devises, catégories, règles d'arrondi. | Budgets typés **multi-devises**, montants `numeric(18,2)`, **arrondi half-up** par défaut, écart = planifié − réalisé. | PMS-FIN-005 ; règles non spécifiées. | Module `finance`. | À VALIDER |
| OQ-009 | Méthodes de calcul de progression et indicateurs. | Progression parent **hybride** derrière une stratégie (`ProgressStrategy`) ; défaut = pondération par durée des enfants. | PMS-EXEC-003. | Module `execution`. | À VALIDER |
| OQ-010 | Formats d'import/export et périmètre de partage externe des rapports. | **Export CSV/JSON** par défaut, derrière une interface `Exporter` extensible ; partage externe **désactivé** par défaut (drapeau). | PMS-REP-004/005 (Should). | Module `reporting`. | À VALIDER |
| OQ-011 | Stratégie de concurrence, verrouillage optimiste, mises à jour simultanées. | **Verrouillage optimiste `@Version`** sur entités mutables ; conflit → **409**. | BP-028. | Toutes tables. | À VALIDER |
| OQ-012 | Politique de rétention des historiques et journaux métier. | Conservation **illimitée** par défaut en MVP ; propriétés de rétention prévues (non appliquées). | Simplicité MVP ; conformité à préciser. | `audit`, `execution_update`. | À VALIDER |
| OQ-013 | Seuils de performance, volumétrie cible, objectifs de disponibilité PMS. | Objectif **99,5 %** (indicatif ASPEN) ; pagination stricte (max 100) ; métriques exposées ; seuils non bloquants. | PMS §2.2/§18.2. | Transverse. | À VALIDER |

## B. Points ouverts du PRD Keycloak Backend (§12)

| ID | Point ouvert | Option par défaut (proposée) | Justification | Impact | Statut |
|---|---|---|---|---|---|
| OQ-014 | Audiences exactes attendues par les trois API. | Audience **paramétrable** par environnement (`app.security.jwt.audience`) ; une valeur par défaut documentée, à remplacer. | KCB-003 ; valeurs à arbitrer. | `configs/security`. | À VALIDER |
| OQ-015 | Mapping final des claims (`sub`, `email`, `username`, `roles/scopes`) et identifiant ASPEN de référence. | Identifiant de référence = **`sub`** ; `email`/`username` informatifs ; rôles/scopes **techniques** non confondus avec permissions métier. Mapping centralisé documenté. | KCB-004, SEC-021. | `configs/security`, `integration`. | À VALIDER |
| OQ-016 | Rôles Admin REST nécessaires au client Identity. | **Hors PMS** (Identity uniquement) — noté pour traçabilité interservices. | KCB-005/007 ; Rôle Identity. | — | À VALIDER |
| OQ-017 | Politique de cache JWKS et tolérance à l'indisponibilité. | Cache JWKS avec **rafraîchissement à la rotation** ; en cas d'indisponibilité → jeton non vérifiable **rejeté** (401). | KCB-002/012, SEC-005. | `configs/security`. | À VALIDER |
| OQ-018 | Contrôle du statut ASPEN sur les endpoints et opérations protégées. | Vérification via `IdentityClient` sur les opérations **protégées** ; **à défaut de contrat**, stub documenté ; en cas d'échec → **fail closed**. | KCB-009, SEC-019/023. | `integration`. | À VALIDER |
| OQ-019 | Durées access/refresh token et révocation. | **Hors PMS** (Keycloak) ; le PMS ne gère pas la révocation : il rejette expiré/mauvaise audience. | CON-001. | — | À VALIDER |
| OQ-020 | Réception et sécurisation des événements Keycloak (suivi de sessions). | **Hors périmètre MVP** ; aucune consommation d'événements Keycloak par le PMS. | PRD §4 hors périmètre. | — | À VALIDER |

## C. Conflits entre documents

| ID | Conflit | Résolution retenue (priorité) | Statut |
|---|---|---|---|
| OQ-021 | **Guide Sécurité** décrit un service **émetteur** de JWT (jjwt, HS256, login, refresh, BCrypt, `PasswordEncoder`). Le **PRD Keycloak** impose que le PMS soit **Resource Server** (validation JWKS, pas d'émission). | **PRD Keycloak prévaut.** Le PMS **n'utilise pas jjwt**, n'émet pas de JWT, n'a ni login/refresh/BCrypt. Sont conservées du guide : `configs/security`, stateless, CSRF désactivé, routes publiques explicites, `anyRequest().authenticated()`, `RestAuthenticationEntryPoint` (401 JSON), `RestAccessDeniedHandler` (403 JSON), `@EnableMethodSecurity`/`@PreAuthorize`, CORS restreint, tests 401/403, refus de l'alg `none`. | À VALIDER |
| OQ-022 | **Guide Architecture** décrit contrôleurs **web** (Thymeleaf/formulaires) **et** api. Le PRD PMS : microservice **REST uniquement**. | **PRD PMS prévaut** : le PMS n'expose que `controllers/api` (`@RestController`, `/api/v1`). Aucun contrôleur `web`. | À VALIDER |
| OQ-023 | Guide Architecture : package commun limité à `configs`/`enums`. Guide Bonnes pratiques : ajoute `common/exceptions`. | Retenir `configs`, `enums` **et** `common` (exceptions transverses), sans logique métier. | À VALIDER |
| OQ-024 | Nom de fichier du PRD PMS : PROMPT cite `PRD_ASPEN_Project_Management_Service_v1_0_1.md` ; fichier réel = `PRD_ASPEN_Project_Management_Service_v1_0.md`. | Utiliser le **fichier réel** ; l'écart de nommage est sans effet fonctionnel. | À VALIDER |
| OQ-025 | Nom de fichier du guide : PROMPT cite `Best_practices_developpment.md` ; fichier réel = `Best practices developpment.md`. | Utiliser le **fichier réel** ; écart de nommage sans effet fonctionnel. | À VALIDER |
| OQ-026 | Guide Sécurité : préfixe d'exemple `com.exemple.projet` ; squelette réel = `fr.ece.project_management_service`. | Retenir le **package réel** `fr.ece.project_management_service` (cohérent avec le squelette). | À VALIDER |
| OQ-027 | Guide Sécurité : autorisation par **rôles** (`Role USER/ADMIN`). PRD : **permissions métier** décidées par Security, rôles/scope techniques distincts. | Les rôles techniques Keycloak servent au contrôle **technique** (`@PreAuthorize` minimal) ; l'autorisation **métier** passe par `SecurityDecisionClient`. | À VALIDER |
| OQ-028 | PRD PMS §8 : « audience/issuer/JWKS distincts par environnement » vs guide Sécurité : issuer `projet-api` statique. | **PRD prévaut** : `issuer`/`audience`/`jwks-uri` **paramétrés par environnement**. | À VALIDER |
| OQ-029 | Guide Sécurité : stockage des jetons côté client (cookies HttpOnly). Le PMS est **API sans état** ; il ne stocke **aucun** jeton. | **Sans objet** pour le PMS (frontend/Keycloak). Le PMS ne gère pas le rafraîchissement. | À VALIDER |
| OQ-030 | PRD PMS §9 : liste d'agrégats sans tables « permissions Admin », « items de baseline », « exceptions de surcharge ». | Ajouts **dérivés** justifiés par PMS-ORG-006, PMS-PLAN-010, PMS-RES-006 (voir `DB_MODEL.md`). | À VALIDER |
| OQ-031 | **Plan L1** liste `enums` (énumérations partagées « minimales ») ; **ARC-003** impose qu'une énum reste dans `entities` du module **tant qu'un seul module l'utilise** (déplacée dans `enums` dès un 2ᵉ consommateur). De plus les **valeurs** exactes des statuts sont un point ouvert (OQ-005). | **Arbitrage utilisateur (2026-12-09)** : créer immédiatement les **13 énumérations** dans `enums` (écart assumé par rapport à ARC-003), avec des **valeurs provisoires**. Les valeurs restent **à valider** (voir OQ-005) ; toute énum introduite par un module peut être ajoutée/complétée ici. | À VALIDER |
| OQ-032 | **SEC-014** est référencée sur **deux périmètres** : masquage des secrets dans les **logs** (`configs`, avec **KCB-013**) et **absence de secret** dans `change_summary` de l'audit (`audit`). | Le volet **`audit`** (SEC-014) est **implémenté** (`NoSecretLeakTest`, refus « fail closed » récursif — TRACEABILITY §8). Le volet **logs** (KCB-013) **reste à implémenter** dans `configs` (mécanisme de masquage/filtrage, hors périmètre du module `audit`), tracé §1 TODO. Le PMS étant Resource Server, il n'émet ni ne journalise de jeton ; le masquage défensif des logs reste à préciser. | À VALIDER |
| OQ-033 | **Représentation du jalon** : `DB_MODEL.md` §3.8 note « table dédiée vs `work_item` de durée nulle **à valider** » ; `MODULES.md` §5 dit « jalons via `type`/`Milestone` » ; l'énum `WorkItemType` contient une valeur `MILESTONE` alors qu'une table `milestone` dédiée existe. | **Défaut retenu (L3, module `wbs`)** : **table dédiée `milestone`** (`project_id`, `work_item_id` nullable, `name`, `date`) exposée par `MilestoneService`/`MilestoneRestController` (`/milestones`). La valeur `WorkItemType.MILESTONE` (provisoire, OQ-005) **n'est pas** utilisée pour représenter un jalon par un élément WBS de durée nulle. Modèle isolé et remplaçable si l'arbitrage retient l'approche « durée nulle ». | À VALIDER |

---

## D. Défauts implémentés derrière abstraction (rappel opérationnel)

| Domaine | Abstraction prévue | Propriété/stratégie |
|---|---|---|
| Autorisation métier | `SecurityDecisionClient` (interface + Impl + Stub) | `app.security.*` |
| Statut compte ASPEN | `IdentityClient` (interface + Impl + Stub) | `app.identity.*` |
| Calcul des dates / chemin critique | `SchedulingStrategy` | propriété de sélection |
| Progression parente | `ProgressStrategy` | propriété de sélection |
| Règles monétaires (arrondi/devise) | `MoneyRoundingPolicy` | propriété |
| Export | `Exporter` | formats configurables |
| Rétention | propriétés non appliquées | `app.retention.*` |
| Décision de refus (fail closed) | politique unique dans `integration` | global |

> **Aucun de ces défauts n'est à considérer comme validé** : ils sont implémentés pour ne pas bloquer
> l'avancement (PROMPT §RÉSOLUTION DES CONFLITS), et révisables dès arbitrage.
