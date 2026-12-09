# RULES_CHECKLIST — Règles vérifiables du Project Management Service (PMS)

> PHASE 0 — Indexation. Règles **dédupliquées et vérifiables**, regroupées par thème.
> Chaque règle renvoie aux exigences de `REQUIREMENTS_INDEX.md` (PMS-xxx, KCB-xxx, ARC-xxx, SEC-xxx, BP-xxx, CON-xxx).
> Case `[ ]` : à cocher lorsqu'un test automatisé ou une revue prouve la règle (voir TRACEABILITY.md).
>
> Priorité de résolution des conflits : **PRD Keycloak > PRD PMS > guides**.
> Statut global : `TODO` (défaut) — mis à jour à chaque module terminé.

---

## A. JWT / validation des jetons

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SEC-01 | [ ] Le PMS est **Resource Server** : il valide localement les access tokens Keycloak et n'en émet jamais. | KCB-001, CON-001, SEC-022 | Revue + tests |
| R-SEC-02 | [ ] La **signature** est vérifiée via les clés publiques **JWKS** (discovery OIDC). | KCB-002, SEC-011 | Test intégration |
| R-SEC-03 | [ ] **issuer**, **audience** et **expiration** sont vérifiés à chaque requête protégée. | KCB-003, SEC-011 | Tests 401 |
| R-SEC-04 | [ ] L'**algorithme** de signature est imposé ; `none` est refusé. | SEC-010 | Test unitaire/intégration |
| R-SEC-05 | [ ] Les clés JWKS sont **mises en cache** et **renouvelées** (rotation) ; une signature non vérifiable est rejetée. | KCB-002, KCB-012 | Test rotation |
| R-SEC-06 | [ ] Token absent/invalide/expiré/mauvaise audience → **401**. | KCB-003, KCB-012, SEC-006 | Tests MockMvc |
| R-SEC-07 | [ ] Absence de droit métier (mais authentifié) → **403** (jamais 200/401). | SEC-007, SEC-018 | Tests MockMvc |
| R-SEC-08 | [ ] Les **tokens Google** ne sont **jamais** acceptés comme access tokens ASPEN. | KCB-011 | Test négatif |
| R-SEC-09 | [ ] Un JWT valide **n'est pas** une autorisation métier suffisante. | KCB-009/§10, SEC-018 | Revue + test |
| R-SEC-10 | [ ] Aucun **token complet ni secret** dans les logs. | KCB-013, SEC-014, BP-037 | Test/Review logs |
| R-SEC-11 | [ ] Le **subject** utilisateur est extrait selon le claim commun retenu (mapping documenté). | KCB-004 | Revue + test |
| R-SEC-12 | [ ] Aucun **login**, **refresh token**, **mot de passe** ni **BCrypt** côté PMS. | CON-001, SEC-022 | Revue |
| R-SEC-13 | [ ] **Aucun accès** à la base Keycloak ni à la base d'un autre service. | KCB-010, PMS-NFR-009 | Revue config |

## B. Autorisation métier / isolation

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SEC-14 | [ ] Chaque opération protégée obtient une décision **ALLOW/DENY** de Security Service avec le contexte exact (acteur, action, ressource, organisation/projet). | SEC-018, PMS §8.2 | Revue + test |
| R-SEC-15 | [ ] **Fail closed** : DENY, timeout, réponse invalide ou indisponibilité → **refus**. | KCB-014, SEC-019 | Test panne Security |
| R-SEC-16 | [ ] **Anti-IDOR** : connaître l'identifiant d'une ressource ne suffit jamais à la lire/modifier. | SEC-016 | Tests négatifs |
| R-SEC-17 | [ ] **Cloisonnement** strict par organisation **et** par projet sur chaque lecture/mutation. | SEC-017, PMS-NFR-001 | Tests négatifs |
| R-SEC-18 | [ ] Le **statut du compte ASPEN** est vérifié selon le contrat Identity (non actif → refus). | KCB-009, SEC-023 | Test + OPEN_QUESTIONS |
| R-SEC-19 | [ ] Les **rôles/scopes techniques** Keycloak sont distincts des **permissions métier** ASPEN. | SEC-021 | Revue |
| R-SEC-20 | [ ] **Owner** : accès automatique aux projets qu'il a créés malgré délégation. | PMS-ORG-007, PMS-PRJ-007, CON-003 | Tests |
| R-SEC-21 | [ ] **Admin** : uniquement les permissions explicitement attribuées (aucun privilège global implicite). | PMS-ORG-006, CON-003 | Tests |
| R-SEC-22 | [ ] Opérations **Owner-only** non délégables (ni à un Admin ni à un Project Manager). | CON-003 | Tests |
| R-SEC-23 | [ ] **Adhésions organisation et projet distinctes**. | PMS-PRJ-006, CON-003 | Revue + test |
| R-SEC-24 | [ ] Appels interservices : **identité de service dédiée + Client Credentials**, scopes/audiences minimaux, TLS hors local. | SEC-020, CON-007 | Revue config |

## C. API REST

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-API-01 | [ ] Préfixe **`/api/v1`**, ressources **au pluriel**, noms (pas de verbes). | BP-010 | Revue OpenAPI |
| R-API-02 | [ ] Verbes HTTP corrects et codes cohérents : 200/201/204/400/401/403/404/409/422/500. | BP-011, BP-012 | Tests MockMvc |
| R-API-03 | [ ] **Pagination + tri + filtres** sur toute collection (jamais de liste non bornée). | BP-013 | Tests + revue |
| R-API-04 | [ ] **Format d'erreur unique** (code métier, message, détails, horodatage, correlationId). | BP-014, PMS-NFR-003 | Test + revue |
| R-API-05 | [ ] **Idempotence** des opérations sensibles/répétables (clé d'idempotence pour POST sensibles). | BP-015, PMS §10 | Tests |
| R-API-06 | [ ] API documentée **OpenAPI**, tenue à jour, exposée. | BP-016, PMS-NFR-002 | Revue |
| R-API-07 | [ ] Aucune **entité JPA** ni champ interne exposé ; DTO request/response distincts. | BP-003, CON-002 | Revue + tests |

## D. Validation et gestion des erreurs

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-VAL-01 | [ ] **Bean Validation** sur tous les DTO `request` (`@NotNull`, `@Size`, `@Email`, …) + `@Valid`. | BP-017 | Tests |
| R-VAL-02 | [ ] Gestion centralisée via **`@RestControllerAdvice`** placé dans `configs`. | BP-018, ARC-015 | Revue |
| R-VAL-03 | [ ] Exceptions métier **explicites** (ressource introuvable, conflit métier) — pas d'exception générique. | BP-019 | Revue |
| R-VAL-04 | [ ] **Jamais** de stack trace, requête SQL ou nom de classe interne dans une réponse d'erreur. | BP-020, SEC-014 | Tests |
| R-VAL-05 | [ ] **Échec rapide** : préconditions validées en début de méthode. | BP-021 | Revue |

## E. Persistance

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-DB-01 | [ ] Migrations **Flyway versionnées**, reproductibles sur base PostgreSQL vierge. | BP-022, DoD PRD §20 | Test IT |
| R-DB-02 | [ ] **`@Transactional`** sur les méthodes du **provider** uniquement (jamais sur les contrôleurs). | ARC-011, BP-023 | Revue |
| R-DB-03 | [ ] Pas de **N+1** (JOIN FETCH / entity graph / projection). | BP-024 | Revue + profiling |
| R-DB-04 | [ ] **Index** sur colonnes de filtre/jointure/tri. | BP-025 | Revue migrations |
| R-DB-05 | [ ] **Contraintes d'intégrité** en base (FK, unicité, non nul) en complément de la validation applicative. | BP-026 | Revue migrations |
| R-DB-06 | [ ] **Aucune FK ni jointure** vers un autre service ; identifiants utilisateur **externes stables** sans FK vers Identity. | PMS §9, PMS-NFR-009 | Revue modèle |
| R-DB-07 | [ ] **Suppression logique** + **audit** (qui/quand) quand l'historique est requis. | BP-027 | Revue |
| R-DB-08 | [ ] **`@Version`** (verrouillage optimiste) sur les entités mutables. | BP-028 | Revue |

## F. Qualité du code

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-BP-01 | [ ] Organisation **par module** (`nom_module`), packages communs `configs`/`enums`. | ARC-001, ARC-002, BP-001 | Revue |
| R-BP-02 | [ ] Règle de dépendance `controller → service → repository`, jamais l'inverse. | ARC-012, BP-001 | Revue |
| R-BP-03 | [ ] Un module ne dépend que de l'**interface service** de l'autre module (jamais de son repository). | ARC-013 | Revue |
| R-BP-04 | [ ] Convention **interface `Service` + `ServiceProvider`** (`@Service`). | ARC-010 | Revue |
| R-BP-05 | [ ] Conventions de nommage : `<Entité>Repository`, `<Entité>CreateRequest`, `<Entité>Response`, `<Entité>Mapper`, `<Entité>Service`, `<Entité>ServiceProvider`, `<Entité>RestController`. | ARC-014 | Revue |
| R-BP-06 | [ ] **Injection par constructeur** ; DTO en `record`. | BP-004 | Revue |
| R-BP-07 | [ ] **SOLID / DRY / KISS** ; pas de sur-ingénierie ; `Optional` en retour. | BP-005 | Revue |
| R-BP-08 | [ ] Pas de logique métier dans contrôleurs ni mappers ; règles dans providers/domaine. | ARC-008, BP-006 | Revue |
| R-BP-09 | [ ] **MapStruct** utilisé pour les conversions (interface `Mapper`). | ARC-009 | Revue |
| R-BP-10 | [ ] **Spotless** (formatage automatique) vert dans le build. | BP-007 | `spotless:check` |
| R-BP-11 | [ ] Aucune dépendance circulaire entre modules. | ARC-016 | Revue |
| R-BP-12 | [ ] Pas de `permitAll()` global ; routes publiques listées explicitement. | SEC-003 | Revue |

## G. Tests

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-TEST-01 | [ ] **Pyramide** : unitaires (provider) + intégration (Testcontainers) + API (MockMvc). | BP-029, PMS-NFR-007 | Revue |
| R-TEST-02 | [ ] Unitaires **JUnit 5 + Mockito** sur les règles métier. | BP-030 | Build |
| R-TEST-03 | [ ] Intégration sur **PostgreSQL réel via Testcontainers**. | BP-031 | Build |
| R-TEST-04 | [ ] **MockMvc** : 401 sans jeton, 401 mauvaise audience/token expiré, 403 permission insuffisante, 200/201 valide. | SEC-008, BP-032 | Build |
| R-TEST-05 | [ ] Tests **négatifs d'isolation** : autre organisation, autre projet, IDOR. | PMS-NFR-001, SEC-016, SEC-017 | Build |
| R-TEST-06 | [ ] **Security Service indisponible → refus** (fail closed). | KCB-014, SEC-019 | Build |
| R-TEST-07 | [ ] Tests **déterministes** (pas d'ordre/horloge/réseau). | BP-033 | Revue |
| R-TEST-08 | [ ] **Un test par bug corrigé**. | BP-034 | Revue PR |
| R-TEST-09 | [ ] **JaCoCo** généré (indicateur, pas objectif). | BP-035, PMS §14 | `verify` |

## H. Observabilité

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-OBS-01 | [ ] Logs **structurés JSON** avec **correlationId/traceId** propagé. | BP-036, PMS-NFR-004 | Revue + test |
| R-OBS-02 | [ ] **Actuator + Micrometer** : latence, erreurs, saturation, pool de connexions. | BP-038, PMS §15 | Revue |
| R-OBS-03 | [ ] **Health** liveness/readiness + check PostgreSQL. | BP-039, PMS §15 | Test |
| R-OBS-04 | [ ] **Timeouts / retries (backoff) / circuit breakers (Resilience4j)** sur appels Security et Identity. | BP-040, PMS §17 | Revue + test |
| R-OBS-05 | [ ] **Journalisation des opérations sensibles** : création/suppression projet, changement d'adhésion, délégation, modification structurante de planification, dépassement budgétaire validé. | CON-005, PMS §11 | Tests |

## I. Configuration

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-CFG-01 | [ ] Configuration **externalisée** ; profils **local / test / prod**. | BP-041, PMS-NFR-008 | Revue |
| R-CFG-02 | [ ] **Validation au démarrage** ; échec rapide si variable obligatoire manquante. | BP-042 | Test démarrage |
| R-CFG-03 | [ ] **Aucun secret dans Git** (env / gestionnaire de secrets). | BP-043, CON-007 | Revue + scan |
| R-CFG-04 | [ ] `issuer` / `jwks` / `audience` **distincts par environnement**. | CON-007, KCB §9 | Revue |

## J. Périmètre (interdits)

| # | Règle vérifiable | Exigences | Vérification |
|---|---|---|---|
| R-SCOPE-01 | [ ] **Aucune logique du moteur de simulation** (horloge simulée, Runs, scénarios, événements aléatoires, classement multicritère). | CON-006, DoD PRD §20 | Revue + grep |
| R-SCOPE-02 | [ ] **Aucune** émission de JWT, gestion de mot de passe, refresh token, fédération Google. | CON-001, SEC-022 | Revue |
| R-SCOPE-03 | [ ] **Aucune** administration Keycloak ni accès à sa base. | CON-001, KCB-010 | Revue |
| R-SCOPE-04 | [ ] **Aucune** édition collaborative temps réel ni synchronisation distribuée. | PMS §3.2 | Revue |
| R-SCOPE-05 | [ ] Contrats Security/Identity non validés → **interface + stub/mock documenté** uniquement. | CON-008 | Revue |
| R-SCOPE-06 | [ ] **Aucune transaction distribuée** entre microservices. | PMS-NFR-006 | Revue |
| R-SCOPE-07 | [ ] Aucun accès direct aux tables d'un autre microservice. | PMS §4.2 | Revue |
