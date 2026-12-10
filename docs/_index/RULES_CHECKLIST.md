# RULES_CHECKLIST — Règles vérifiables du Project Management Service (PMS)

> PHASE 0 — Indexation. Règles **dédupliquées et vérifiables**, regroupées par thème.
> Chaque règle renvoie aux exigences de `REQUIREMENTS_INDEX.md` (PMS-xxx, KCB-xxx, ARC-xxx, SEC-xxx, BP-xxx, CON-xxx).
> Case `[ ]` : à cocher lorsqu'un test automatisé ou une revue prouve la règle (voir TRACEABILITY.md).
>
> Priorité de résolution des conflits : **PRD Keycloak > PRD PMS > guides**.
> Statut global : **`DONE` (vérification finale au Lot 6)** — build `verify` vert (**334 tests : 243 unitaires + 91 IT**, Spotless, JaCoCo).
> Trois règles restent **partielles / non applicables** et sont annotées ci-dessous : **R-SEC-10** (masquage des secrets dans les logs — volet journalisation applicative couvert, mécanisme transverse `SEC-014` encore ouvert, OQ-032), **R-API-05** (clé d'idempotence — non requise par les opérations actuelles) et **R-OBS-01** (logs JSON structurés — `correlationId` propagé mais sortie non-JSON).

---

## A. JWT / validation des jetons

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SEC-01 | [x] Le PMS est **Resource Server** : il valide localement les access tokens Keycloak et n'en émet jamais. | KCB-001, CON-001, SEC-022 | Revue + `HardeningGuardTest` |
| R-SEC-02 | [x] La **signature** est vérifiée via les clés publiques **JWKS** (discovery OIDC). | KCB-002, SEC-011 | `JwtValidationIT` |
| R-SEC-03 | [x] **issuer**, **audience** et **expiration** sont vérifiés à chaque requête protégée. | KCB-003, SEC-011 | `JwtValidationIT`, tests 401 |
| R-SEC-04 | [x] L'**algorithme** de signature est imposé ; `none` est refusé. | SEC-010 | `JwtValidationIT` (alg `none`) |
| R-SEC-05 | [x] Les clés JWKS sont **mises en cache** et **renouvelées** (rotation) ; une signature non vérifiable est rejetée. | KCB-002, KCB-012 | `JwtValidationIT` (clé inconnue rejetée) + cache `NimbusJwtDecoder` (revue) |
| R-SEC-06 | [x] Token absent/invalide/expiré/mauvaise audience → **401**. | KCB-003, KCB-012, SEC-006 | Tests MockMvc |
| R-SEC-07 | [x] Absence de droit métier (mais authentifié) → **403** (jamais 200/401). | SEC-007, SEC-018 | Tests MockMvc |
| R-SEC-08 | [x] Les **tokens Google** ne sont **jamais** acceptés comme access tokens ASPEN. | KCB-011 | `JwtValidationIT` (mauvais issuer/audience) |
| R-SEC-09 | [x] Un JWT valide **n'est pas** une autorisation métier suffisante. | KCB-009/§10, SEC-018 | Revue + `Stub/RestSecurityDecisionClientTest` |
| R-SEC-10 | [ ] Aucun **token complet ni secret** dans les logs. | KCB-013, SEC-014, BP-037 | **Partiel** : volet journalisation applicative (`audit`) couvert par `NoSecretLeakTest` ; mécanisme transverse de masquage des logs encore ouvert (**OQ-032**, TRACEABILITY §1) |
| R-SEC-11 | [x] Le **subject** utilisateur est extrait selon le claim commun retenu (mapping documenté). | KCB-004 | `CurrentActor` (revue + tests) |
| R-SEC-12 | [x] Aucun **login**, **refresh token**, **mot de passe** ni **BCrypt** côté PMS. | CON-001, SEC-022 | Revue + `HardeningGuardTest` |
| R-SEC-13 | [x] **Aucun accès** à la base Keycloak ni à la base d'un autre service. | KCB-010, PMS-NFR-009 | Revue config + `HardeningGuardTest` |

## B. Autorisation métier / isolation

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SEC-14 | [x] Chaque opération protégée obtient une décision **ALLOW/DENY** de Security Service avec le contexte exact (acteur, action, ressource, organisation/projet). | SEC-018, PMS §8.2 | Revue + `SecurityDecisionTest`, `*AuthorizationTest` |
| R-SEC-15 | [x] **Fail closed** : DENY, timeout, réponse invalide ou indisponibilité → **refus**. | KCB-014, SEC-019 | `RestSecurityDecisionClientTest` |
| R-SEC-16 | [x] **Anti-IDOR** : connaître l'identifiant d'une ressource ne suffit jamais à la lire/modifier. | SEC-016 | Tests négatifs `*RestControllerIT` (404 cloisonné) |
| R-SEC-17 | [x] **Cloisonnement** strict par organisation **et** par projet sur chaque lecture/mutation. | SEC-017, PMS-NFR-001 | Tests négatifs `*RestControllerIT` (403 inter-org / inter-projet) |
| R-SEC-18 | [x] Le **statut du compte ASPEN** est vérifié selon le contrat Identity (non actif → refus). | KCB-009, SEC-023 | `RestIdentityClientTest`, `AspenAccountStatusTest` |
| R-SEC-19 | [x] Les **rôles/scopes techniques** Keycloak sont distincts des **permissions métier** ASPEN. | SEC-021 | Revue |
| R-SEC-20 | [x] **Owner** : accès automatique aux projets qu'il a créés malgré délégation. | PMS-ORG-007, PMS-PRJ-007, CON-003 | `Organization/ProjectAuthorizationTest` |
| R-SEC-21 | [x] **Admin** : uniquement les permissions explicitement attribuées (aucun privilège global implicite). | PMS-ORG-006, CON-003 | `OrganizationPermissionServiceProviderTest` |
| R-SEC-22 | [x] Opérations **Owner-only** non délégables (ni à un Admin ni à un Project Manager). | CON-003 | `OrganizationAuthorizationTest` |
| R-SEC-23 | [x] **Adhésions organisation et projet distinctes**. | PMS-PRJ-006, CON-003 | Revue + `ProjectMembershipServiceProviderTest` |
| R-SEC-24 | [x] Appels interservices : **identité de service dédiée + Client Credentials**, scopes/audiences minimaux, TLS hors local. | SEC-020, CON-007 | Revue config + `ClientCredentialsTokenProviderTest` |

## C. API REST

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-API-01 | [x] Préfixe **`/api/v1`**, ressources **au pluriel**, noms (pas de verbes). | BP-010 | Revue OpenAPI |
| R-API-02 | [x] Verbes HTTP corrects et codes cohérents : 200/201/204/400/401/403/404/409/422/500. | BP-011, BP-012 | Tests MockMvc |
| R-API-03 | [x] **Pagination + tri + filtres** sur toute collection (jamais de liste non bornée). | BP-013 | `PagingSupportTest` + tests IT |
| R-API-04 | [x] **Format d'erreur unique** (code métier, message, détails, horodatage, correlationId). | BP-014, PMS-NFR-003 | `GlobalExceptionHandlerTest` + revue |
| R-API-05 | [ ] **Idempotence** des opérations sensibles/répétables (clé d'idempotence pour POST sensibles). | BP-015, PMS §10 | **Non implémenté** : les mutations exposées sont soit naturellement réjouables (`PUT`/`PATCH`/`DELETE`), soit non dupliquables par nature ; aucune clé d'idempotence `POST` n'est requise au périmètre actuel (à réévaluer si un `POST` sensible non idempotent est ajouté) |
| R-API-06 | [x] API documentée **OpenAPI**, tenue à jour, exposée. | BP-016, PMS-NFR-002 | `OpenApiIT` |
| R-API-07 | [x] Aucune **entité JPA** ni champ interne exposé ; DTO request/response distincts. | BP-003, CON-002 | Revue + `HardeningGuardTest` |

## D. Validation et gestion des erreurs

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-VAL-01 | [x] **Bean Validation** sur tous les DTO `request` (`@NotNull`, `@Size`, `@Email`, …) + `@Valid`. | BP-017 | Tests IT (422) |
| R-VAL-02 | [x] Gestion centralisée via **`@RestControllerAdvice`** placé dans `configs`. | BP-018, ARC-015 | Revue (`GlobalExceptionHandler`) |
| R-VAL-03 | [x] Exceptions métier **explicites** (ressource introuvable, conflit métier) — pas d'exception générique. | BP-019 | Revue + `ExceptionMappingTest` |
| R-VAL-04 | [x] **Jamais** de stack trace, requête SQL ou nom de classe interne dans une réponse d'erreur. | BP-020, SEC-014 | `GlobalExceptionHandlerTest` |
| R-VAL-05 | [x] **Échec rapide** : préconditions validées en début de méthode. | BP-021 | Revue providers |

## E. Persistance

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-DB-01 | [x] Migrations **Flyway versionnées**, reproductibles sur base PostgreSQL vierge. | BP-022, DoD PRD §20 | `FlywayMigrationIT` |
| R-DB-02 | [x] **`@Transactional`** sur les méthodes du **provider** uniquement (jamais sur les contrôleurs). | ARC-011, BP-023 | Revue |
| R-DB-03 | [x] Pas de **N+1** (JOIN FETCH / entity graph / projection). | BP-024 | Revue (agrégations via contrats de service, listings bornés) |
| R-DB-04 | [x] **Index** sur colonnes de filtre/jointure/tri. | BP-025 | Revue migrations `V2..V9` |
| R-DB-05 | [x] **Contraintes d'intégrité** en base (FK, unicité, non nul) en complément de la validation applicative. | BP-026 | Revue migrations |
| R-DB-06 | [x] **Aucune FK ni jointure** vers un autre service ; identifiants utilisateur **externes stables** sans FK vers Identity. | PMS §9, PMS-NFR-009 | Revue modèle + `HardeningGuardTest` |
| R-DB-07 | [x] **Suppression logique** + **audit** (qui/quand) quand l'historique est requis. | BP-027 | Revue (§8 `audit`) |
| R-DB-08 | [x] **`@Version`** (verrouillage optimiste) sur les entités mutables. | BP-028 | Revue (`AbstractAuditedEntity`) |

## F. Qualité du code

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-BP-01 | [x] Organisation **par module** (`nom_module`), packages communs `configs`/`enums`. | ARC-001, ARC-002, BP-001 | Revue |
| R-BP-02 | [x] Règle de dépendance `controller → service → repository`, jamais l'inverse. | ARC-012, BP-001 | Revue |
| R-BP-03 | [x] Un module ne dépend que de l'**interface service** de l'autre module (jamais de son repository). | ARC-013 | Revue |
| R-BP-04 | [x] Convention **interface `Service` + `ServiceProvider`** (`@Service`). | ARC-010 | Revue |
| R-BP-05 | [x] Conventions de nommage : `<Entité>Repository`, `<Entité>CreateRequest`, `<Entité>Response`, `<Entité>Mapper`, `<Entité>Service`, `<Entité>ServiceProvider`, `<Entité>RestController`. | ARC-014 | Revue |
| R-BP-06 | [x] **Injection par constructeur** ; DTO en `record`. | BP-004 | Revue |
| R-BP-07 | [x] **SOLID / DRY / KISS** ; pas de sur-ingénierie ; `Optional` en retour. | BP-005 | Revue |
| R-BP-08 | [x] Pas de logique métier dans contrôleurs ni mappers ; règles dans providers/domaine. | ARC-008, BP-006 | Revue |
| R-BP-09 | [x] **MapStruct** utilisé pour les conversions (interface `Mapper`). | ARC-009 | Revue |
| R-BP-10 | [x] **Spotless** (formatage automatique) vert dans le build. | BP-007 | `spotless:check` |
| R-BP-11 | [x] Aucune dépendance circulaire entre modules. | ARC-016 | Revue (DAG, MODULES §13) |
| R-BP-12 | [x] Pas de `permitAll()` global ; routes publiques listées explicitement. | SEC-003 | Revue (`SecurityConfig.PUBLIC_PATHS`) |

## G. Tests

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-TEST-01 | [x] **Pyramide** : unitaires (provider) + intégration (Testcontainers) + API (MockMvc). | BP-029, PMS-NFR-007 | Revue (243 unitaires + 91 IT) |
| R-TEST-02 | [x] Unitaires **JUnit 5 + Mockito** sur les règles métier. | BP-030 | Build |
| R-TEST-03 | [x] Intégration sur **PostgreSQL réel via Testcontainers**. | BP-031 | Build (`AbstractPostgresIT`) |
| R-TEST-04 | [x] **MockMvc** : 401 sans jeton, 401 mauvaise audience/token expiré, 403 permission insuffisante, 200/201 valide. | SEC-008, BP-032 | Build (`*RestControllerIT`) |
| R-TEST-05 | [x] Tests **négatifs d'isolation** : autre organisation, autre projet, IDOR. | PMS-NFR-001, SEC-016, SEC-017 | Build |
| R-TEST-06 | [x] **Security Service indisponible → refus** (fail closed). | KCB-014, SEC-019 | `RestSecurityDecisionClientTest` |
| R-TEST-07 | [x] Tests **déterministes** (pas d'ordre/horloge/réseau). | BP-033 | Revue (horodatages jamais comparés à une valeur fixe ; aucun appel réseau réel — stubs/clients Mockito, Testcontainers local) |
| R-TEST-08 | [x] **Un test par bug corrigé**. | BP-034 | Revue PR (journal TRACEABILITY §10) |
| R-TEST-09 | [x] **JaCoCo** généré (indicateur, pas objectif). | BP-035, PMS §14 | `verify` |

## H. Observabilité

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-OBS-01 | [ ] Logs **structurés JSON** avec **correlationId/traceId** propagé. | BP-036, PMS-NFR-004 | **Partiel** : propagation `correlationId` implémentée et testée (`CorrelationIdFilterTest`) ; sortie de logs **non** au format JSON structuré (logging par niveau uniquement — `application-{local,test,prod}.yaml`). À activer si l'exigence de logs JSON est confirmée. |
| R-OBS-02 | [x] **Actuator + Micrometer** : latence, erreurs, saturation, pool de connexions. | BP-038, PMS §15 | Revue (`application.yaml`) |
| R-OBS-03 | [x] **Health** liveness/readiness + check PostgreSQL. | BP-039, PMS §15 | `ActuatorHealthIT` |
| R-OBS-04 | [x] **Timeouts / retries (backoff) / circuit breakers (Resilience4j)** sur appels Security et Identity. | BP-040, PMS §17 | `ResilienceExecutorTest` |
| R-OBS-05 | [x] **Journalisation des opérations sensibles** : création/suppression projet, changement d'adhésion, délégation, modification structurante de planification, dépassement budgétaire validé. | CON-005, PMS §11 | `AuditServiceProviderTest` + tests providers métier |

## I. Configuration

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-CFG-01 | [x] Configuration **externalisée** ; profils **local / test / prod**. | BP-041, PMS-NFR-008 | Revue |
| R-CFG-02 | [x] **Validation au démarrage** ; échec rapide si variable obligatoire manquante. | BP-042 | `ConfigValidationTest` |
| R-CFG-03 | [x] **Aucun secret dans Git** (env / gestionnaire de secrets). | BP-043, CON-007 | Revue + scan (`HardeningGuardTest`) |
| R-CFG-04 | [x] `issuer` / `jwks` / `audience` **distincts par environnement**. | CON-007, KCB §9 | Revue (`application-{local,test,prod}.yaml`) |

## J. Périmètre (interdits)

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SCOPE-01 | [x] **Aucune logique du moteur de simulation** (horloge simulée, Runs, scénarios, événements aléatoires, classement multicritère). | CON-006, DoD PRD §20 | `NoSimulationLogicTest` |
| R-SCOPE-02 | [x] **Aucune** émission de JWT, gestion de mot de passe, refresh token, fédération Google. | CON-001, SEC-022 | Revue + `HardeningGuardTest` |
| R-SCOPE-03 | [x] **Aucune** administration Keycloak ni accès à sa base. | CON-001, KCB-010 | Revue |
| R-SCOPE-04 | [x] **Aucune** édition collaborative temps réel ni synchronisation distribuée. | PMS §3.2 | Revue |
| R-SCOPE-05 | [x] Contrats Security/Identity non validés → **interface + stub/mock documenté** uniquement. | CON-008 | `IntegrationConfigTest` |
| R-SCOPE-06 | [x] **Aucune transaction distribuée** entre microservices. | PMS-NFR-006 | Revue |
| R-SCOPE-07 | [x] Aucun accès direct aux tables d'un autre microservice. | PMS §4.2 | Revue config |
