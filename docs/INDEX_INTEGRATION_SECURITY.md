# INDEX_INTEGRATION_SECURITY — Phase 0 (lecture & indexation)

> Livrable de **Phase 0** du `docs/PROMPT_integration_security_service.md`.
> Aucun code applicatif n'est produit dans cette phase : ce document **indexe**, **cartographie** et
> **isole les hypothèses**. Il doit être validé avant la Phase 1 (incrément 1).
>
> **`SERVICE_CIBLE = aspen-project-management-service`** (déduit du répertoire de travail ; Identity
> Service n'est pas le dépôt courant).
>
> Autorités de vérité et priorité de conflit appliquées : **PRD Security §1** (le « quoi ») >
> **guides architecture/sécurité** (structure & sécurité) > **guide bonnes pratiques** (le
> « comment »). Les éventuelles `DECISIONS.md`/`INDEX.md`/`AGENTS.md` préexistantes prévaluent, mais
> **aucune n'existe** dans ce dépôt (voir §0.1).

---

## 0. État des lieux avant indexation

### 0.1 Fichiers sources de vérité

| # | Fichier attendu (PROMPT §1) | État | Chemin réel |
|---|---|---|---|
| 1 | `PRD_ASPEN_Integration_Security_Service_Identity_Project_Management_v1_0.md` | **Trouvé** (nom légèrement différent : `_v1.0.md`) | `docs/PRD_ASPEN_Integration_Security_Service_Identity_Project_Management_v1.0.md` |
| 2 | `DOCUMENTATION_architecture_spring_boot.md` | **Trouvé** | `docs/DOCUMENTATION_architecture_spring_boot.md` |
| 3 | `DOCUMENTATION_securite_spring_boot.md` | **Trouvé** | `docs/DOCUMENTATION_securite_spring_boot.md` |
| 4 | `Best_practices_developpment.md` | **Trouvé** (nom réel avec espace : `Best practices developpment.md`) | `docs/Best practices developpment.md` |
| 5 | `AGENTS.md`, `INDEX.md`, `DECISIONS.md` | `AGENTS.md`/`INDEX.md` **ABSENTS** ; `DECISIONS.md` **créé** en Incrément 1 | `docs/DECISIONS.md` |
| 6 | Contrat OpenAPI `docs.json` du Security Service | **FOURNI / VERSIONNÉ** (Incrément 6) | `src/test/resources/contracts/security-service.docs.json` (OpenAPI 3.1.0, « ASPEN Security Service API », v1) |

**Signalements immédiats (PROMPT §1) :**

- **`docs.json` (contrat OpenAPI réel)** : signalé **absent** en Phase 0, il a été **fourni et
  versionné** en **Incrément 6** sous `src/test/resources/contracts/security-service.docs.json`
  (OpenAPI 3.1.0, « ASPEN Security Service API », v1). L'exigence **SEC-INT-F-012 / NF-007 /
  OPEN-10** (test de contrat comparant le client au `docs.json` versionné) est **satisfaite** par
  `SecurityContractTest` (cf. §6.6). *(Signalement d'origine : contrat introuvable ⇒ travail
  provisoire sur la base du PRD §6, emplacement `docs/contracts/security-service.docs.json`
  proposé — **obsolète**, remplacé par l'emplacement test-resources ci-dessus.)*
- **`AGENTS.md` / `INDEX.md` / `DECISIONS.md` absents** ⇒ les « règles de travail déjà actées » et
  décisions antérieures ne sont pas disponibles. La Phase 0 s'appuie donc sur les index de Phase 0
  **déjà présents** (voir §0.2). `DECISIONS.md` devra être **créé** dès la Phase 1 pour tracer les
  arbitrages d'intégration.

> Sources de vérité **complémentaires déjà présentes** et réutilisées (Phase 0 antérieure du PMS) :
> `docs/_index/REQUIREMENTS_INDEX.md`, `docs/_index/RULES_CHECKLIST.md`, `docs/_index/OPEN_QUESTIONS.md`,
> `docs/_index/TRACEABILITY.md`, `docs/_index/IMPLEMENTATION_PLAN.md`, `docs/_index/MODULES.md`,
> `docs/_index/DB_MODEL.md`.

### 0.2 État d'implémentation existant (déterminant pour cet incrément)

Le dépôt contient **déjà** une intégration inter-services **provisoire**, issue du PRD
**Keycloak Backend** (`KCB-xxx`) et non du PRD Security v1.0. Points structurants :

- Le PMS est **Resource Server** : `configs/security/SecurityConfig` valide localement le JWT
  (signature JWKS RS256, issuer, audience, expiration, `sub`) — déjà conforme à **SEC-INT-F-003**.
- Un client de décision **provisoire** existe : `integration/security/SecurityDecisionClient`
  (interface) + `RestSecurityDecisionClient` + `StubSecurityDecisionClient`, avec
  `SecurityDecisionRequest`/`SecurityDecisionResponse`/`SecurityDecision`.
- La **chaîne d'autorisation** métier existe : `integration/authorization/AuthorizationChain`
  (`requireAuthorized(...)`) + `configs/security/CurrentActor`.
- ⚠️ **Divergence majeure avec le PRD Security v1.0** : le client existant transmet un **jeton de
  service (Client Credentials)** via `integration/auth/ServiceTokenProvider`, alors que le PRD §4/§10
  impose l'**option B** : transmettre le **même JWT utilisateur** entrant. Voir **C-01** (§3).
- Le contrat actuel est **paramétré et provisoire** : route par défaut `/api/v1/decisions` (au lieu de
  `/api/v1/authorization/decisions`), corps `actorUserId/organizationId/projectId` (au lieu de
  `actorId/scopeType/scopeId/context`), réponse `{decision, reason}` (au lieu des 6 champs OpenAPI).
  Voir **C-03/C-04/C-05** (§3).
- Le mode par défaut est **stub `DENY`** (`IntegrationConfig`), les clients réels s'activant par
  configuration (`app.integration.security.mode=rest`).

> **Conséquence** : cet incrément est un **durcissement/alignement** de l'existant vers le PRD
> Security v1.0, non une création ex nihilo. La carte des exigences (§1) référence pour chaque
> exigence la **classe cible** en distinguant `EXISTANT (à adapter)`, `À CRÉER` et `PARTIEL`.

### 0.3 Emplacement proposé des composants (à valider en Phase 0 — PROMPT §3)

Le PROMPT §3 propose un **module racine `security`** (`<racine>.security`). Le dépôt possède déjà un
module fonctionnel **`integration`** (`integration/security`, `integration/identity`,
`integration/authorization`, `integration/auth`, `integration/config`, `integration/resilience`) qui
remplit exactement ce rôle de « clients sortants inter-services ». Le guide d'architecture (ARC-001 /
ARC-013) impose **un module = un package fonctionnel** et le passage d'un module à l'autre **par
interface service**.

| Élément (PROMPT §3) | Emplacement proposé (aligné sur l'existant) | Justification |
|---|---|---|
| `SecurityServiceClient` (appel HTTP) | `integration/security/SecurityServiceClient` (interface) + `integration/security/providers/SecurityServiceClientProvider` | Remplace/complète `SecurityDecisionClient`/`RestSecurityDecisionClient` |
| `AuthorizationRequestFactory` | `integration/security/AuthorizationRequestFactory` | Construit la requête depuis les faits métier |
| `AuthorizationService` (`requirePermission(...)`) | `integration/authorization/AuthorizationService` + `providers` | Succède à `AuthorizationChain` |
| DTO `AuthorizationDecisionRequest` / `AuthorizationDecisionResponse` | `integration/security/dto/request` et `integration/security/dto/response` | Remplace `SecurityDecisionRequest`/`Response` |
| Exceptions + mapping | `integration/security/exception` + handler dans `configs/error/GlobalExceptionHandler` | Handler global déjà dans `configs` (ARC-015) |
| `SecurityClientConfiguration` | `configs/integration/SecurityClientConfiguration` | Configuration transverse (URL, timeouts, TLS, sérialisation, corrélation) |
| `ActorIdResolver` | `integration/security/ActorIdResolver` (interface + impl `sub`) | Point d'extension OPEN-01 |
| Enums `Decision`, `ScopeType`, `ReasonCode` | `enums` (package commun) | Partagés / transverses (ARC-002/ARC-003) |
| Constantes de codes de permission | `integration/security/PermissionCodes` (classe dédiée unique) | OPEN-05 : un seul endroit à modifier |

> Décision de nommage (`integration` vs `security`) : **à trancher** — voir **C-02** (§3).

---

## 1. Carte des exigences

Légende **Statut** : `EXISTANT` (déjà conforme), `À ADAPTER` (existant à aligner), `À CRÉER`,
`PARTIEL` (couverture incomplète).

### 1.1 Exigences fonctionnelles (PRD §7) — SEC-INT-F-001 … F-012

| ID | Exigence (condensé) | Source (PRD §) | Module / classe cible | Test(s) de couverture | Statut |
|---|---|---|---|---|---|
| **SEC-INT-F-001** | Client HTTP dédié vers Security, configuré par URL externe | §7, §14 | `integration/security/SecurityServiceClient` (interface) + `providers/…` ; `configs/integration/SecurityClientConfiguration` | `SecurityServiceClientTest` (à créer) ; `IntegrationPropertiesTest` (existant) | À ADAPTER (existant : `RestSecurityDecisionClient` + `IntegrationConfig`) |
| **SEC-INT-F-002** | Transmettre le **JWT utilisateur** entrant dans `Authorization: Bearer`, sans le journaliser ni le modifier | §4, §10 | `integration/security/providers/SecurityServiceClientProvider` (extraction du token depuis `SecurityContext`/`JwtAuthenticationToken`, **transmission telle quelle**) | `SecurityServiceClientTest` (en-tête transmis à l'identique) ; `IT-013` (aucun token loggé) | À ADAPTER (existant : transmet un jeton Client Credentials — **C-01**) |
| **SEC-INT-F-003** | Valider localement le JWT **avant** tout appel à Security | §5, §10 | `configs/security/SecurityConfig` (`jwtDecoder` : JWKS RS256, issuer, audience, exp, `sub`) | `JwtValidationIT` (existant) | EXISTANT |
| **SEC-INT-F-004** | `actorId` issu d'un **claim validé** (`sub`) ou d'une correspondance Identity documentée ; jamais du frontend | §7, §10, OPEN-01 | `integration/security/ActorIdResolver` (défaut `sub` ; extension Identity) | `IT-007` ; `ActorIdResolverTest` (à créer) | À CRÉER (existant : `CurrentActor.userId()` + repli Identity dans `AuthorizationChain`) |
| **SEC-INT-F-005** | Construire `resourceType/resourceId/scopeType/scopeId` depuis les **données du service métier** | §7, §9 | `integration/security/AuthorizationRequestFactory` appelé par les providers métier (`ProjectServiceProvider`, `OrganizationServiceProvider`, …) | `IT-008`, `IT-009` ; `ProjectAuthorizationTest`, `OrganizationAuthorizationTest` (existants) | À ADAPTER (existant : requête construite dans `AuthorizationChain` avec `organizationId/projectId`) |
| **SEC-INT-F-006** | **Décision stricte** : seule `200 + decision=="ALLOW"` poursuit | §6.3, §11 | `integration/authorization/providers/AuthorizationServiceProvider` (`requirePermission`) ; `enums/Decision` | `IT-001`, `IT-002` ; `SecurityDecisionTest` (existant, parsing) | À ADAPTER |
| **SEC-INT-F-007** | `DENY` ⇒ arrêt de l'opération + **403** (ou 404 selon confidentialité) | §11 | `AuthorizationServiceProvider` + `configs/error/GlobalExceptionHandler` + `configs/security/RestAccessDeniedHandler` | `IT-002` ; `GlobalExceptionHandlerTest` (existant) | À ADAPTER |
| **SEC-INT-F-008** | **Fail closed** : timeout, indisponibilité, réseau, 5xx, réponse vide/invalide ⇒ refus | §11 | `integration/security/providers/SecurityServiceClientProvider` (tout échec ⇒ DENY) | `IT-005`, `IT-006`, `IT-011` ; `RestSecurityDecisionClientTest` (existant) | À ADAPTER |
| **SEC-INT-F-009** | `decisionId` + `correlationId` propagés dans les logs applicatifs | §12 | `RestSecurityServiceClient` (log `decisionId/reasonCode/decision/correlationId/action/resourceType/scopeType`) + `configs/logging/CorrelationId` | `IT-012`, `IT-013` ; `CorrelationIdFilterTest` (existant) ; log de décision dans `RestSecurityServiceClientTest` | **ADAPTÉ** (Inc 4 : `decisionId`/`reasonCode`/`correlationId` journalisés, sans bearer) |
| **SEC-INT-F-010** | `context` **minimal**, fiable, sans donnée sensible superflue | §7, §12 | `AuthorizationRequestFactory` + validation DTO | `AuthorizationDecisionRequestTest` (livré) ; `AuthorizationRequestFactoryTest` (existant) | **ADAPTÉ** (Inc 4 : bornes/`@NotBlank`/cohérence portée/`context` immuable) |
| **SEC-INT-F-011** | Aucune dépendance/lecture directe de `security_db` | §4, §7 | aucune datasource additionnelle ; garde de build | `HardeningGuardTest` (existant) | EXISTANT |
| **SEC-INT-F-012** | Contrat OpenAPI **versionné** + couvert par **tests de contrat** | §7, §16 | `src/test/resources/contracts/security-service.docs.json` + `SecurityContractTest` | `SecurityContractTest` | **LIVRÉ** (Inc 6) |

### 1.2 Exigences non fonctionnelles (PRD §13) — SEC-INT-NF-001 … NF-008

| ID | Exigence (condensé) | Source (PRD §) | Module / classe cible | Test(s) de couverture | Statut |
|---|---|---|---|---|---|
| **SEC-INT-NF-001** | Disponibilité sûre : aucun fallback permissif, aucun cache permissif | §13 | `SecurityServiceClientProvider` (fail closed) | `IT-005` ; `RestSecurityDecisionClientTest` (existant) | À ADAPTER |
| **SEC-INT-NF-002** | Mesurer p50/p95/p99 des appels de décision | §12, §13 | Micrometer sur `RestSecurityServiceClient` (`Timer`), percentiles via `management.metrics.distribution.percentiles`, exposé par Actuator | `SecurityMetricsTest` (livré) ; `ActuatorHealthIT` (existant, base) | **LIVRÉ** (Inc 4) |
| **SEC-INT-NF-003** | Timeouts explicites configurables par environnement | §11, §13 | `configs/integration/SecurityClientConfiguration` (connect/read) + `IntegrationProperties.Resilience` | `IntegrationPropertiesTest` (existant) + `ConfigValidationTest` | À ADAPTER |
| **SEC-INT-NF-004** | Aucun token/secret dans code source ni logs | §10, §13 | `configs/logging/MaskingConverter` + `logback-spring.xml` ; aucun secret en dur | `NoSecretLeakTest`, `MaskingConverterTest`, `HardeningGuardTest` (existants) ; tests de non-fuite client (Inc 4) | **PARTIEL** (volet journalisation applicative couvert, y compris en-tête `Authorization` ; mécanisme transverse `SEC-014` encore ouvert — OQ-032) |
| **SEC-INT-NF-005** | Client REST encapsulé derrière un service applicatif commun | §14 | `SecurityServiceClient` (interface) + `AuthorizationService` | revue + `IntegrationConfigTest` (existant) | À ADAPTER |
| **SEC-INT-NF-006** | Client **mockable** + tests d'intégration (WireMock/MockWebServer puis Security réel) | §16 | interface + `StubSecurityDecisionClient` (mock) + profil d'IT dédié | `RestSecurityDecisionClientTest`, `StubSecurityDecisionClientTest` (existants) + IT WireMock (à créer) | À ADAPTER |
| **SEC-INT-NF-007** | Contrat OpenAPI versionné, changements rétrocompatibles | §13 | `src/test/resources/contracts/security-service.docs.json` | `SecurityContractTest` | **LIVRÉ** (Inc 6) |
| **SEC-INT-NF-008** | Logs structurés, `correlationId`, métriques, traces **sans bearer** | §12, §13 | `CorrelationId`/`CorrelationIdFilter` + logging client + Micrometer | `IT-012`, `IT-013`, `SecurityMetricsTest`, `RestSecurityServiceClientTest` | **PARTIEL** (métriques + log de décision structuré livrés, sans bearer ; sortie de logs **non-JSON** : cf. `R-OBS-01`) |

### 1.3 Tests exigés (PRD §16) — IT-001 … IT-014

| ID | Scénario | Attendu | Test cible | Statut |
|---|---|---|---|---|
| **IT-001** | JWT valide, décision `ALLOW` | Opération métier exécutée | `SecurityServiceClientWireMockIT` (ALLOW, IT réel) + `*RestControllerIT` | **LIVRÉ** (Inc 6) |
| **IT-002** | JWT valide, décision `DENY` | Aucune mutation ; **403** | `SecurityServiceClientWireMockIT` (DENY, aucune mutation) + `*SecurityDecisionChainIT` | **LIVRÉ** (Inc 6) |
| **IT-003** | JWT absent/expiré | **401** ; aucun droit accordé | `JwtValidationIT`, `SecurityConfigIT` (existants) | EXISTANT |
| **IT-004** | Audience Security absente | Token rejeté ; aucun `ALLOW` | `JwtValidationIT` (mauvaise audience) — à étendre à l'audience Security | À ADAPTER (OPEN-03/04) |
| **IT-005** | Security indisponible | Fail closed ; rien d'exécuté | `SecurityServiceClientWireMockIT` (503/429/500 ⇒ 503, sans mutation) + `RestSecurityServiceClientTest` | **LIVRÉ** (Inc 6) |
| **IT-006** | Timeout Security | Fail closed ; erreur technique contrôlée | `SecurityServiceClientWireMockIT` (réponse tardive > délai de lecture ⇒ 503) | **LIVRÉ** (Inc 6) |
| **IT-007** | `actorId` incohérent avec le sujet validé | Rejet ou `DENY`, jamais `ALLOW` | `SecurityServiceClientWireMockIT` (en-têtes forgés ignorés) + `IdentityActorIdResolverTest` | **LIVRÉ** (Inc 6) |
| **IT-008** | `scopeType=PROJECT` et `scopeId` incohérent | `DENY` / validation rejetée | `SecurityServiceClientWireMockIT` (portée `PROJECT` cohérente) + `AuthorizationDecisionRequestTest` (rejet à la construction) | **LIVRÉ** (Inc 6) |
| **IT-009** | Accès inter-organisation / inter-projet | Aucune fuite ; refus | `*RestControllerIT` (tests négatifs d'isolation, existants) | EXISTANT (à compléter) |
| **IT-010** | Révocation d'un rôle | Décision suivante conforme (aucun cache permissif) | `SecurityServiceClientWireMockIT` (aucun cache permissif) + rappel OPEN-07 | **LIVRÉ** (Inc 6) |
| **IT-011** | Réponse JSON invalide | Fail closed | `SecurityServiceClientWireMockIT` (JSON invalide ⇒ 503) + `RestSecurityServiceClientTest` | **LIVRÉ** (Inc 6) |
| **IT-012** | Correlation ID présent | Même corrélation dans les deux services | `SecurityServiceClientWireMockIT` (en-tête propagé à l'identique) + `CorrelationIdFilterTest` | **LIVRÉ** (Inc 6) |
| **IT-013** | Logs applicatifs | Aucun bearer token ni secret | `NoSecretLeakTest`, `MaskingConverterTest`, `RestSecurityServiceClientTest` (non-fuite client) | **ADAPTÉ** (Inc 4 : masquage `Authorization` + non-fuite au succès/échec) |
| **IT-014** | Opération self-service Identity | Conforme à la matrice validée | **Hors `SERVICE_CIBLE` courant** (Identity) — tracé pour la campagne Identity | N/A ici (OPEN-09) |

> Couverture complémentaire exigée (PRD §16) : `400`, `401`, `403`, `404`, `429`, `5xx`, réponse
> vide, `decision` inconnue, en-tête `Authorization` transmis **à l'identique**, et `DENY` **sans
> mutation en base** (vérifier l'absence d'effet de bord).

### 1.4 Definition of Done (PRD §16)

| # | Critère DoD | Couverture / preuve | Statut |
|---|---|---|---|
| D1 | Les deux services valident localement le JWT avant tout appel Security | `SecurityConfig` + `JwtValidationIT` (PMS) | EXISTANT (PMS) |
| D2 | Le client HTTP transmet le JWT utilisateur **sans le modifier** | `SecurityServiceClientWireMockIT` (en-tête `Authorization` transmis à l'identique) ; `RestSecurityServiceClientTest` | **LIVRÉ** (Inc 6) |
| D3 | Appels centralisés dans un composant dédié et configurable (aucun appel en contrôleur) | `SecurityServiceClient` + `AuthorizationService` ; revue contrôleurs (aucun appel `AuthorizationService`/`SecurityServiceClient` dans `*/controllers/**`, cf. §6.5) | **LIVRÉ** (Inc 5) |
| D4 | Codes de permission **validés dans le catalogue** | `PermissionCodes` (OPEN-05) — catalogue réel à confirmer | À CRÉER (bloqué : OPEN-05) |
| D5 | `DENY` et erreurs techniques empêchent l'opération métier | fail closed + `GlobalExceptionHandler` ; preuve IT sans mutation en base (Inc 6) | **LIVRÉ** (Inc 3/6) |
| D6 | Tests couvrent ALLOW, DENY, 401, 403, timeout, 5xx, audience, portée | §1.3 (IT-001…IT-014) | PARTIEL (Inc 6 : reste **audience Security** — IT-004, OPEN-03/04) |
| D7 | Traces corrélées, sans aucun token | `CorrelationId` + masquage + `NoSecretLeakTest` | PARTIEL (C-07) |
| D8 | Contrat OpenAPI **versionné** et vérifié par tests | `src/test/resources/contracts/security-service.docs.json` + `SecurityContractTest` | **LIVRÉ** (Inc 6) |
| D9 | Checklist R-ARCH / R-SEC / R-BP cochée ; `INDEX.md` + `DECISIONS.md` à jour | ce document + `DECISIONS.md` (D-001…D-012) | **LIVRÉ** (Inc 1→6) |

---

## 2. Checklist des règles de bonnes pratiques (à revérifier à chaque incrément)

Règles extraites des documents 2, 3 et 4 (PROMPT §1.1.2). Références : `ARC` = guide Architecture,
`SEC` = guide Sécurité, `BP` = guide Bonnes pratiques. Case `[ ]` = à cocher sur preuve (test/revue).

### 2.1 Architecture (guide `DOCUMENTATION_architecture_spring_boot.md`)

| # | Règle | Source | Vérification |
|---|---|---|---|
| R-ARCH-01 | [ ] Un module = un package fonctionnel, avec sous-packages `entities/repository/dtos/controllers/mapper/services(+providers)` selon le besoin. | §1, §4 | Revue structure `integration` |
| R-ARCH-02 | [ ] Packages communs `configs` (config transverse, aucune logique métier) et `enums` (énums partagées). | §3.1, §3.2 | Revue |
| R-ARCH-03 | [ ] Énum utilisée par ≥ 2 modules placée dans `enums` (`Decision`, `ScopeType`, `ReasonCode`). | §3.2 | Revue |
| R-ARCH-04 | [ ] Séparation **interface service** + **provider `@Service`** ; les appelants dépendent de l'interface. | §4.6 | Revue (`SecurityServiceClient`, `AuthorizationService`) |
| R-ARCH-05 | [ ] Aucune logique métier dans les contrôleurs ; appels centralisés hors contrôleurs. | §4.4, §5 | Revue contrôleurs (aucun appel Security en contrôleur) |
| R-ARCH-06 | [ ] Conversions via `mapper` (interface), jamais de copie champ-à-champ dans services/contrôleurs. | §4.5 | Revue DTO ↔ décision |
| R-ARCH-07 | [ ] Dépendances `controller → service → repository`, jamais l'inverse ; pas de cycle entre modules. | §6 | Revue |
| R-ARCH-08 | [ ] Communication inter-modules **via l'interface service** de l'autre module (jamais son repository). | §6 | Revue (les modules métier consomment `AuthorizationService`) |
| R-ARCH-09 | [ ] Erreurs gérées de façon centralisée (`@RestControllerAdvice` dans `configs`). | §10 | `GlobalExceptionHandler` |
| R-ARCH-10 | [ ] Aucune entité JPA retournée par un contrôleur ; DTO request/response distincts. | §4.1, §4.3, §10 | `HardeningGuardTest` |
| R-ARCH-11 | [ ] Conventions de nommage respectées (`<Entité>Service`/`…Provider`/`…RestController`…). | §7 | Revue |
| R-ARCH-12 | [ ] Configuration du module déposée dans `configs` (ex. `SecurityClientConfiguration`). | §9 | Revue |

### 2.2 Sécurité (guide `DOCUMENTATION_securite_spring_boot.md` + PRD §10)

| # | Règle | Source | Vérification |
|---|---|---|---|
| R-SEC-01 | [ ] Validation **signature + issuer + exp + nbf(si présent) + audience** à chaque requête. | §11 + PRD §10 | `JwtValidationIT` |
| R-SEC-02 | [ ] Algorithme imposé ; `none` refusé. | §11 | `JwtValidationIT` |
| R-SEC-03 | [ ] Token transmis = **access token utilisateur** uniquement (jamais ID token ni refresh). | PRD §10 | Revue + test en-tête exact |
| R-SEC-04 | [ ] **Aucun** token/secret dans logs, traces, exceptions, métriques, audit. | §9, §11 | `NoSecretLeakTest`, `MaskingConverterTest` |
| R-SEC-05 | [ ] TLS obligatoire hors local ; `http://localhost:8081` = dev seulement. | §11 + PRD §10 | `SecurityHardeningIT`, config par profil |
| R-SEC-06 | [ ] Absence de droit métier ⇒ **403** (jamais 200/401). | §9 | tests MockMvc |
| R-SEC-07 | [ ] Token absent/invalide/expiré/mauvaise audience ⇒ **401**. | §9 | tests MockMvc |
| R-SEC-08 | [ ] Secrets via variables d'environnement ; jamais en Git. | §5, §11 | `HardeningGuardTest` |
| R-SEC-09 | [ ] Config CORS explicite, jamais `*` avec identifiants. | §11 | `CorsConfigTest` |
| R-SEC-10 | [ ] Le PMS reste **Resource Server** (aucune émission de jeton, pas d'auth propre). | §3, §13 | `HardeningGuardTest` |
| R-SEC-11 | [ ] Ne pas ignorer le statut du compte ASPEN quand le contrat l'exige (OPEN-06). | PRD §8, §17 | `AuthorizationChain`/`IdentityClient` |

### 2.3 Bonnes pratiques (guide `Best practices developpment.md`)

| # | Règle | Source | Vérification |
|---|---|---|---|
| R-BP-01 | [ ] Fins les contrôleurs, logique en service ; injection par constructeur ; DTO `record` immuables. | §1, §6 | Revue |
| R-BP-02 | [ ] Validation des entrées en bordure (`@NotBlank`, `@Size`, cohérence `scopeType`/`scopeId`) + `@Valid`. | §3 | tests de validation DTO |
| R-BP-03 | [ ] Exceptions métier **explicites** ; jamais de détail interne (stack/SQL/classe) dans la réponse. | §3 | `GlobalExceptionHandlerTest` |
| R-BP-04 | [ ] **Échouer vite** : préconditions en début de méthode. | §3 | Revue |
| R-BP-05 | [ ] Format d'erreur **uniforme** (code, message, horodatage, `correlationId`). | §2 | `GlobalExceptionHandlerTest` |
| R-BP-06 | [ ] Timeouts, retries bornés (backoff) et circuit breaker sur appels externes. | §8 | `ResilienceExecutorTest` |
| R-BP-07 | [ ] **Retries jamais** sur opération métier non idempotente ; jamais transformer une indisponibilité en autorisation. | §8 + PRD §11 | Revue + tests fail closed |
| R-BP-08 | [ ] Logs **structurés** avec `correlationId` ; aucun log de donnée sensible. | §9 | `CorrelationIdFilterTest`, revue logging |
| R-BP-09 | [ ] **Métriques** (latence, débit, erreurs, saturation) via Actuator + Micrometer. | §9 | Actuator/Micrometer |
| R-BP-10 | [ ] **Health** liveness/readiness exposés. | §9 | `ActuatorHealthIT` |
| R-BP-11 | [ ] Configuration **externalisée**, profils par environnement, valeurs par défaut sûres + validation au démarrage. | §10 | `ConfigValidationTest`, `IntegrationStartupValidatorTest` |
| R-BP-12 | [ ] **Aucun secret** dans le code/config versionnée. | §4, §10 | `HardeningGuardTest` |
| R-BP-13 | [ ] Tests **unitaires (Mockito)** + **intégration (Testcontainers)** + **contrat** (MockMvc/WireMock). | §7 | pyramide de tests |
| R-BP-14 | [ ] Tests **déterministes** (ni ordre, ni horloge, ni réseau réel). | §7 | Revue |
| R-BP-15 | [ ] **Un test par bug corrigé**. | §7 | revue PR |
| R-BP-16 | [ ] Analyse statique + formatage (**Spotless**) verts dans le build. | §6 | `spotless:check` |
| R-BP-17 | [ ] Commentaires expliquant le **pourquoi**, pas le quoi. | §12 | Revue |
| R-BP-18 | [ ] Documenter l'API / les décisions (ADR) ; README à jour. | §12 | `DECISIONS.md`, ce document |

---

## 3. Cartographie des conflits et ambiguïtés

Priorité appliquée (PROMPT §1) : **PRD Security (le quoi) > guides archi/sécurité (structure &
sécurité) > guide bonnes pratiques (le comment) > décisions non disponibles (`DECISIONS.md` absent)**.

| ID | Conflit / ambiguïté | Documents en tension | Résolution retenue | Impact | Statut |
|---|---|---|---|---|---|
| **C-01** | **Transmission du jeton** : le PRD impose de transmettre le **JWT utilisateur** (option B, §4/§10) ; l'existant transmet un **jeton de service (Client Credentials)** (`ServiceTokenProvider`). | PRD §4/§10 vs code `RestSecurityDecisionClient` | **PRD prévaut** : le client transmettra le **JWT entrant tel quel**. `ServiceTokenProvider` reste possible pour d'**autres** appels mais **ne doit plus** servir au flux de décision. | Cœur de l'incrément 1 | **À VALIDER** |
| **C-02** | **Emplacement du module** : PROMPT §3 propose `<racine>.security` ; le dépôt possède déjà le module fonctionnel `integration` (`integration.security`, `integration.identity`…). | PROMPT §3 vs ARC-001/ARC-013 | Conserver le module **`integration`** (un module = un package fonctionnel) et y placer le client ; `configs` pour `SecurityClientConfiguration`, `enums` pour les énums partagées. | Structure | **À VALIDER** |
| **C-03** | **Route d'appel** : PRD §6 impose `POST /api/v1/authorization/decisions` ; config existante = `/api/v1/decisions`. | PRD §6 vs `application.yaml` | **PRD prévaut** : aligner `decision-path` sur `/api/v1/authorization/decisions`. | Requête sortante | **À VALIDER** |
| **C-04** | **Corps de requête** : PRD §6.2 = `actorId, action, resourceType, resourceId, scopeType, scopeId, context` ; existant = `actorUserId, organizationId, projectId, attributes`. | PRD §6.2 vs `SecurityDecisionRequest` | **PRD prévaut** : nouveau DTO `AuthorizationDecisionRequest` conforme au schéma OpenAPI (avec cohérence `scopeType`/`scopeId`). | Contrat | **À VALIDER** |
| **C-05** | **Réponse** : PRD §6.3 = `decision, decisionId, reasonCode, policyVersion, evaluatedAt, correlationId` ; existant = `{decision, reason}`. | PRD §6.3 vs `SecurityDecisionResponse` | **PRD prévaut** : étendre la réponse à `AuthorizationDecisionResponse` (6 champs) pour tracer `decisionId`/`reasonCode` (F-009). | Observabilité/audit | **À VALIDER** |
| **C-06** | **Champ `clientService`** : le PRD interdit d'inventer un champ `clientService` dans le corps (service appelant déduit du JWT côté Security). | PRD §10 (vigilance) vs tentation d'ajouter un champ | **PRD prévaut** : ne jamais ajouter `clientService` au corps JSON. | Contrat | **À VALIDER** |
| **C-07** | **Masquage des secrets dans les logs** : exigé (NF-004/BP §9) ; mécanisme transverse encore ouvert (`OQ-032`, `R-SEC-10`). | BP §9 vs `docs/_index` (OQ-032) | Traiter le volet **client Security** (ne rien logger de token) ; le masquage transverse global reste suivi comme point ouvert existant. | Sécurité | **À VALIDER** |
| **C-08** | **Nom du fichier PRD** : PROMPT cite `…_v1_0.md` ; fichier réel `…_v1.0.md`. | PROMPT §1 vs téléphone réel | Utiliser le **fichier réel** ; écart de nommage sans effet fonctionnel. | — | **À VALIDER** |
| **C-09** | **Visitor/architecture** : le guide Sécurité décrit un service **émetteur** de JWT (jjwt, login, refresh, BCrypt) ; le PMS est **Resource Server** (déjà tranché en `OQ-021`). | guide Sécurité §7 vs PRD §10 | **Déjà résolu** : aucune émission de jeton ; on conserve du guide stateless, CSRF off, routes publiques explicites, 401/403 JSON. | — | **À VALIDER** (rappel) |
| **C-10** | **Portée `scopeType`** : le PRD définit `{PLATFORM, ORGANIZATION, PROJECT}` ; l'existant modélise `organizationId`/`projectId` séparés. | PRD §6.2/§9 vs `SecurityDecisionRequest` | **PRD prévaut** : `scopeType`/`scopeId` explicites, `scopeId` **obligatoire** pour ORGANIZATION/PROJECT et **interdit** pour PLATFORM. | Contrat + validation | **À VALIDER** |

> **Rappel de traçabilité** : les points ouverts précédents `OQ-002` (contrat Security non finalisé),
> `OQ-014/015` (audience/claims), `OQ-018` (statut ASPEN) et `OQ-027` (rôles techniques ≠
> permissions métier) recoupent les points `OPEN-xx` de ce document ; ils sont conservés dans
> `docs/_index/OPEN_QUESTIONS.md` et devront être consolidés lors de la création de `DECISIONS.md`.

---

## 4. Registre des points ouverts (PRD §17) — OPEN-01 … OPEN-10

Règle (PROMPT §4) : **ne pas bloquer**, retenir l'hypothèse la plus sûre, l'**isoler** derrière une
interface ou une propriété `application.yml`, la marquer `[HYPOTHÈSE OPEN-xx]` dans le code et dans
`DECISIONS.md`, et la signaler à chaque compte rendu.

| ID | Question ouverte (PRD §17) | Hypothèse de travail retenue | Isolation (interface / propriété) | À changer quand l'arbitrage tombe |
|---|---|---|---|---|
| **OPEN-01** | Claim JWT fournissant `actorId` (`sub` vs identifiant ASPEN Identity) | Défaut **`sub`** Keycloak ; correspondance Identity en extension | Interface `integration/security/ActorIdResolver` (impl `SubActorIdResolver`) | Remplacer l'impl par la correspondance Identity documentée |
| **OPEN-02** | Comment Security identifie le service appelant (azp/audience/preuve technique) | **Ne rien mettre dans le corps** ; service déduit du JWT côté Security | Aucune propriété de corps ; note dans le client | Confirmer le claim (`azp`/audience) ; **ne pas** ajouter `clientService` |
| **OPEN-03 / OPEN-04** | Audience `security-service` présente dans le token / même JWT accepté ? | **Audience attendue paramétrable** ; test qui échoue si l'audience est absente | Propriété `app.security.expected-audience` (à créer/renommer) | Ajuster l'audience ; éventuel échange de jeton si option B non retenue |
| **OPEN-05** | Codes de permission exacts du catalogue Identity / PM | Codes **centralisés** dans un seul fichier, marqués « à confirmer » | `integration/security/PermissionCodes` (classe unique) | Remplacer par les codes réels du catalogue Security |
| **OPEN-06** | Contrat de vérification du statut de compte Identity↔Security | **Ne pas** implémenter de route non décrite ; seul `reasonCode=ACCOUNT_STATUS_UNAVAILABLE` traité comme `DENY` | `enums/ReasonCode` (valeur dédiée) | Brancher la route interne réelle si elle est spécifiée |
| **OPEN-07** | Politique timeout/retry/cache des décisions | Timeouts **configurables** ; **retries bornés** (défaut 0 ou 1, GET-like only) ; **aucun cache** des décisions par défaut | `IntegrationProperties.Resilience` + politique client | Ajuster timeouts/retries ; introduire un cache **invalidable** seulement si arbitré |
| **OPEN-08** | En-tête de corrélation standard | Défaut **`X-Correlation-Id`** | Propriété `app.correlation-id.header` (existant) + `AppProperties` | Changer l'en-tête (`traceparent`…) via configuration |
| **OPEN-09** | Opérations Identity self-service vs permission centrale | **Hors `SERVICE_CIBLE` courant** ; par défaut toute opération non exemptée passe par Security | Liste/config explicite (module Identity) | Traiter dans la campagne Identity |
| **OPEN-10** | Le serveur OpenAPI local = build déployé ? | **Contrat `docs.json` fourni et versionné** (Inc 6) : `src/test/resources/contracts/security-service.docs.json` | Test de contrat `SecurityContractTest` | Recorréler le contrat versionné avec le build déployé à chaque livraison Security |

---

## 5. Hypothèses ouvertes durables (rappel `[HYPOTHÈSE]`)

Après implémentation, les emplacements suivants devront porter le marqueur `[HYPOTHÈSE OPEN-xx]` :

- `ActorIdResolver` (OPEN-01) · `app.security.expected-audience` (OPEN-03/04) ·
  `PermissionCodes` (OPEN-05) · `ReasonCode.ACCOUNT_STATUS_UNAVAILABLE` (OPEN-06) ·
  politique retry/cache (OPEN-07) · `app.correlation-id.header` (OPEN-08) ·
  `src/test/resources/contracts/security-service.docs.json` (OPEN-10).

---

## 6. Synthèse Phase 0 — prochaines étapes

- **Incrément 1 (socle)** : `enums` (`Decision`, `ScopeType`, `ReasonCode`) ; DTO
  `AuthorizationDecisionRequest`/`Response` avec validation (`@NotBlank`, `@Size`, cohérence
  `scopeType`/`scopeId`) ; `configs/integration/SecurityClientConfiguration` (URL externe, timeouts,
  TLS) ; `SecurityServiceClient` (transmission du **JWT utilisateur**, propagation `correlationId`) ;
  filtre/MDC. *(F-001, F-002, F-009, NF-003, NF-005)*
- Puis incréments 2 → 6 selon PROMPT §5 (validation JWT locale → décision stricte fail closed →
  observabilité/secrets → branchement métier → tests de contrat).
- **Prérequis manquants à lever** : ~~fournir `docs.json`~~ (**fourni**, OPEN-10/D8 levés en Inc 6) ;
  trancher C-01/C-02 (spring org) et OPEN-05 (catalogue de permissions).

### 6.1 État de l'Incément 1 — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| Énumération `Decision` (ALLOW/DENY, `parse` fail closed) | **Livré** | `enums/Decision.java` |
| Énumération `ScopeType` (PLATFORM/ORGANIZATION/PROJECT) | **Livré** | `enums/ScopeType.java` |
| Énumération `ReasonCode` | **Reporté** (vocabulaire non figé, cf. `DECISIONS.md`) | — |
| DTO `AuthorizationDecisionRequest` (PRD §6.2, cohérence `scopeType`/`scopeId`) | **Livré** | `integration/security/dto/request/` |
| DTO `AuthorizationDecisionResponse` (PRD §6.3, 6 champs bruts) | **Livré** | `integration/security/dto/response/` |
| Accès au JWT utilisateur entrant | **Livré** | `configs/security/CurrentAccessToken.java` |
| `SecurityServiceClient` (interface) + implémentations REST/stub | **Livré** | `integration/security/` |
| Route par défaut `/api/v1/authorization/decisions` (config + code) | **Livré** | `application.yaml`, `IntegrationProperties` |
| Propagation `correlationId` (en-tête + MDC) | **Livré** | `RestSecurityServiceClient` |
| `SecurityClientConfiguration` dédié (TLS/timeouts) | **Reporté** (timeouts portés par `IntegrationConfig`) | `integration/config/IntegrationConfig.java` |
| Branchement `AuthorizationChain` sur le nouveau contrat | **Livré** (mapping org/projet → `scopeType`/`scopeId`) | `integration/authorization/AuthorizationChain.java` |
| Tests unitaires (client REST fail closed, stub, DTO, chaîne) | **Livré** | `src/test/.../integration/security/`, `.../authorization/` |

> L'ancienne intégration provisoire `SecurityDecision*` (PRD Keycloak Backend) est **supprimée** au
> profit du contrat PRD Security v1.0. Les tests d'intégration `*SecurityDecisionChainIT` restent
> valides (ils s'appuient sur le stub `DENY` désormais exposé par `StubSecurityServiceClient`).

### 6.2 État de l'Incément 2 (validation JWT locale) — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| Signature via JWKS + algorithme RS256 imposé (alg `none` refusé) | **Déjà en place**, vérifié | `configs/security/SecurityConfig.java` + `JwtValidationIT` |
| Émetteur (`iss`) | **Déjà en place**, vérifié | idem |
| Audience (`aud`) | **Déjà en place**, vérifié | idem |
| Expiration (`exp`) | **Déjà en place**, vérifié | idem |
| Non-avant (`nbf`) | **Déjà en place** ; test ajouté (`rejectsTokenThatIsNotYetValid`) | `JwtDecoderLifecycleTest` |
| Claim `sub` obligatoire | **Déjà en place**, vérifié | `JwtDecoderLifecycleTest`, `JwtValidationIT` |
| Fail closed si JWKS indisponible / clé retirée | **Déjà en place**, vérifié | `JwtDecoderLifecycleTest` |
| `ActorIdResolver` (interface + impl) | **Livré** | `integration/security/ActorIdResolver.java`, `IdentityActorIdResolver.java` |
| Branchement de `AuthorizationChain` sur `ActorIdResolver` | **Livré** | `integration/authorization/AuthorizationChain.java` |
| Tests unitaires (résolution `actorId`, repli `sub`, `nbf`) | **Livré** | `IdentityActorIdResolverTest`, `AuthorizationChainTest`, `JwtDecoderLifecycleTest` |

> SEC-INT-F-003 et SEC-INT-F-004 sont donc couvertes : aucun appel à Security n'est effectué avant
> validation locale du jeton, et l'`actorId` provient exclusivement du sujet validé et de sa
> correspondance Identity (jamais d'une valeur fournie par le client). Aucun changement de contrat
> n'a été nécessaire côté décodeur : la validation existante couvrait déjà l'exigence ; l'apport de
> cet incrément est l'`ActorIdResolver` et la preuve de couverture (`nbf`).

### 6.3 État de l'Incrément 3 (décision stricte et fail closed) — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| `AuthorizationRequestFactory` (portée/ressource/`context` depuis les faits métier) | **Livré** | `integration/authorization/AuthorizationRequestFactory.java` |
| `AuthorizationService.requirePermission(...)` (point de contrôle unique) | **Livré** | `integration/authorization/AuthorizationService.java` + `providers/AuthorizationServiceProvider.java` |
| Interprétation **stricte** de la réponse (`Decision.fromValue`, seules `ALLOW`/`DENY`) | **Livré** | `enums/Decision.java`, `integration/security/RestSecurityServiceClient.java` |
| Mapping complet PRD §11 (200/ALLOW, DENY, décision absente/inconnue, JSON invalide, 400/401/403/404/409/429/5xx, timeout, réseau, jeton absent) | **Livré** | `RestSecurityServiceClient` ; preuve `RestSecurityServiceClientTest` |
| `DENY` explicite ⇒ **403** | **Livré** | `AuthorizationServiceProvider` → `AccessDeniedException` → `RestAccessDeniedHandler` |
| Indisponibilité/timeout/5xx/429/réponse invalide ⇒ **503** contrôlé | **Livré** | `common/exception/AuthorizationUnavailableException` (`ErrorCode.DEPENDENCY_UNAVAILABLE`) + `configs/error/GlobalExceptionHandler` |
| Remplacement de `AuthorizationChain` par `AuthorizationService` chez les 8 gardes métier | **Livré** | `organisation`, `projet`, `wbs`, `planification`, `execution`, `ressource`, `finance`, `reporting` (`services/*Authorization`) |
| Messages API stables et format d'erreur uniforme (`ApiError`) | **Livré** (aucun handler additionnel requis) | `configs/error/GlobalExceptionHandler` (déjà `@RestControllerAdvice`) |
| Tests unitaires (`RestSecurityServiceClientTest`, `AuthorizationServiceProviderTest`, `AuthorizationRequestFactoryTest`, `*AuthorizationTest`) | **Livré** | `src/test/.../integration/`, `.../{organisation,projet,wbs}/services/` |

> **Changement de comportement par rapport à l'Incrément 1** : une indisponibilité de Security ne
> produit plus un `DENY` silencieux (403) mais une **erreur technique contrôlée 503**
> (`AuthorizationUnavailableException`), conformément au PRD §11 (« erreur technique contrôlée,
> 503 possible »). Le `DENY` explicite reste un 403. Voir `DECISIONS.md` — **D-008** (qui
> **remplace** la partie « échec technique ⇒ DENY » de **D-006**).

### 6.4 État de l'Incrément 4 (observabilité & hygiène des secrets) — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| Métrique `aspen.security.decision` (Micrometer `Timer`) — comptage par issue `outcome=ALLOW\|DENY\|UNAVAILABLE` et distinction `error=NONE\|TIMEOUT\|OTHER` | **Livré** | `integration/security/RestSecurityServiceClient.java` |
| Latence p50/p95/p99 déclarée par configuration et exposée par Actuator | **Livré** | `src/main/resources/application.yaml` (`management.metrics.distribution.percentiles.aspen.security.decision`) |
| Injection du `MeterRegistry` dans le câblage du client réel | **Livré** | `integration/config/IntegrationConfig.java` |
| Log de décision **structuré** (action, resourceType, resourceId, scopeType, correlationId) **sans `actorId`** | **Livré** | `RestSecurityServiceClient` (log succès) |
| Log d'indisponibilité conservé (fail closed, SEC-INT-F-008) **sans jeton** | **Livré** | `RestSecurityServiceClient` (log `WARN`) |
| Masquage de l'en-tête `Authorization` même **sans schéma `Bearer`** | **Livré** | `configs/logging/MaskingConverter.java` (motif `AUTHORIZATION_HEADER`) |
| Tests : métriques (ALLOW/DENY séparés, 5xx/timeout ⇒ jamais `ALLOW`, percentiles) | **Livré** | `.../integration/security/SecurityMetricsTest.java` |
| Tests : non-fuite de jeton au **succès** et à l'**échec** (exception + causes + logs) | **Livré** | `.../integration/security/RestSecurityServiceClientTest.java` |
| Tests : bornes de longueur, `@NotBlank`, cohérence `scopeType`/`scopeId`, `context` immuable | **Livré** | `.../integration/security/dto/request/AuthorizationDecisionRequestTest.java` |
| Tests : masquage `Authorization` (séparateur/casse variables, sans `Bearer`) | **Livré** | `.../configs/logging/MaskingConverterTest.java` |
| `IntegrationConfigTest` / `IntegrationStartupValidatorTest` alignés sur la dépendance `MeterRegistry` | **Livré** | `.../integration/config/` |

> **Décision instrumentale** : les percentiles sont calculés via un `MeterFilter` (mécanisme utilisé
> par Spring Boot pour `management.metrics.distribution.percentiles`), et non par une configuration
> de `SimpleConfig` — cette dernière n'expose pas `distributionStatisticConfig()` dans la version de
> Micrometer du projet. Voir `DECISIONS.md` — **D-009**.
>
> **Rappel de périmètre** : la **sortie de logs reste non-JSON** (`R-OBS-01`) ; seules les métriques
> et le contenu structuré des messages sont livrés ici. Le mécanisme de masquage **transverse**
> (`SEC-014`, OQ-032) demeure ouvert : l'Inc 4 renforce le masquage côté journalisation applicative.

### 6.5 État de l'Incrément 5 (branchement des points de contrôle métier) — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| `AuthorizationService.requirePermission(...)` appelé par la garde de **chaque** module (point de contrôle unique) | **Livré** | `integration/authorization/AuthorizationService.java` + `providers/AuthorizationServiceProvider.java` |
| Gardes métier `*Authorization.requireAuthorized(action, resourceType, resourceId, organizationId [, projectId])` déléguant à `AuthorizationService` | **Livré** | `organisation/services/OrganizationAuthorization.java`, `projet/services/ProjectAuthorization.java` (+ `wbs`, `planification`, `execution`, `ressource`, `finance`, `reporting`) |
| Construction **PROJECT** / **ORGANIZATION** / **PLATFORM** (jamais depuis le frontend, PRD §9) | **Livré** | `integration/authorization/AuthorizationRequestFactory.java` (projet > organisation > plateforme) |
| Constantes `action` / `resourceType` **par module** (provisoires tant que OPEN-05 non figé) | **Livré** | constantes privées dans chaque `*ServiceProvider` (p. ex. `ORGANIZATION`, `PROJECT`, `WBS_ITEM`, `RESOURCE_ASSIGNMENT`, `FINANCE_BUDGET`, `EXECUTION_UPDATE`, `REPORTING_EXPORT`) |
| Appel placé **au début** de la méthode métier, **avant toute mutation** (BP-04 « échouer vite ») | **Livré** | tous les providers métier protégés |
| **Ordre** de la chaîne : (1) statut du compte ASPEN → (2) décision Security (fail closed) → (3) périmètre local | **Livré** | `AuthorizationServiceProvider` (1↔2) puis `*Authorization.requireProject/requireViewable/…` (3) |
| Périmètre local conservé comme **troisième maillon** (propriétaire / membre actif / créateur) | **Livré** | `organisation/services/OrganizationAuthorization.java`, `projet/services/ProjectAuthorization.java` |
| **Exception documentée — lecture de l'audit projet** (`GET /projects/{id}/audit`) : périmètre **seul**, sans appel à `AuthorizationService` | **Livré** (exception assumée) | `audit/services/providers/AuditServiceProvider.java` + `projet/services/ProjectAuditScopeVerifier.java` |
| Aucun appel à Security depuis un **contrôleur** (R-ARCH-05) | **Vérifié** | revue `*/controllers/**` (aucun appel `AuthorizationService`/`SecurityServiceClient`) |

> **Rappel de la décision** : voir `DECISIONS.md` — **D-010**. Les codes d'**action** et de
> **`resourceType`** sont des constantes **privées au provider de chaque module** (un seul endroit à
> faire évoluer) et demeurent **provisoires** jusqu'à la fixation du catalogue de permissions
> (**OPEN-05**). La **portée** est dérivée exclusivement des **faits métier** côté serveur, jamais
> d'une entrée cliente (PRD §9).
>
> **Exception de périmètre (audit)** : la lecture de la piste d'audit d'un projet reste protégée par
> le **seul périmètre** projet (`AuditScopeVerifier` → `ProjectAuthorization.requireProject` /
> `requireViewable`), **sans** décision Security — protection anti-IDOR (SEC-016/017) jugée
> suffisante ; un éventuel `audit.read` du catalogue reste à confirmer (**OPEN-05**).
>
> **Exigences** : SEC-INT-F-005, SEC-INT-NF-005 ; PRD §9, §10 ; KC-PM-005/007/009.

### 6.6 État de l'Incrément 6 (tests de contrat et de sécurité complets) — **livré**

| Élément prévu | État | Emplacement |
|---|---|---|
| Dépendance de test **WireMock** (`org.wiremock:wiremock-standalone`, version `3.13.2`, port dynamique) | **Livré** | `pom.xml` (`wiremock.version`, dépendance `test`) |
| IT HTTP réels traversant un socket TCP (chaîne contrôleur → garde → `AuthorizationService` → `RestSecurityServiceClient`) | **Livré** | `src/test/.../integration/security/SecurityServiceClientWireMockIT.java` |
| Activation du **seul** client Security en mode réel (`mode=rest`, `base-url`→WireMock) ; **Identity reste en stub** | **Livré** | `@DynamicPropertySource` de l'IT (`app.integration.security.*`) |
| Résilience **déterministe** en test (aucune nouvelle tentative, circuit jamais ouvert, délais courts) | **Livré** | `@DynamicPropertySource` de l'IT (`app.integration.resilience.*`) |
| IT-001 (ALLOW ⇒ 201 + mutation vérifiée) et IT-002 (DENY ⇒ 403, **sans** mutation) | **Livré** | `SecurityServiceClientWireMockIT` |
| IT-005 (503/429/500 ⇒ 503 `DEPENDENCY_UNAVAILABLE`, sans mutation) et IT-006 (réponse tardive > délai de lecture ⇒ 503, même si le corps tardif vaut `ALLOW`) | **Livré** | `SecurityServiceClientWireMockIT` |
| IT-007 (en-têtes clients forgés ignorés ; `actorId` = sujet validé) | **Livré** | `SecurityServiceClientWireMockIT` + `IdentityActorIdResolverTest` |
| IT-008 (portée `PROJECT` **cohérente** construite depuis les faits métier) | **Livré** | `SecurityServiceClientWireMockIT` + `AuthorizationDecisionRequestTest` (rejet à la construction) |
| IT-010 (aucun cache permissif), IT-011 (JSON invalide ⇒ 503), IT-012 (en-tête `Authorization` + corrélation transmis à l'identique) | **Livré** | `SecurityServiceClientWireMockIT` |
| Contrat OpenAPI **versionné** dans le dépôt + **test de contrat** (`SecurityContractTest`, 6 assertions) | **Livré** | `src/test/resources/contracts/security-service.docs.json` + `src/test/.../integration/security/SecurityContractTest.java` |
| **Definition of Done** — vérification finale (PRD §16) | **Revue ci-dessous** | §1.4 |

> **Portée de l'IT-008** : la portée **incohérente** (`scopeType=PROJECT` sans `scopeId`) ne peut pas
> être produite de bout en bout — elle est rejetée dès la construction du DTO
> (`AuthorizationDecisionRequestTest`). L'IT prouve donc la **cohérence** de la portée construite
> côté serveur (SEC-INT-F-005 / PRD §9), complémentaire et non redondant.
>
> **Non couvert ici (assumé)** : IT-003/IT-004 (validation JWT locale — `JwtValidationIT`) ; IT-009
> (isolation — `*RestControllerIT`) ; IT-013 (non-fuite — `NoSecretLeakTest`/`MaskingConverterTest`/
> `RestSecurityServiceClientTest`) ; IT-014 (hors `SERVICE_CIBLE`). Restent ouverts : **D4**
> (catalogue de permissions, OPEN-05) et **D6** (volet *audience Security*, OPEN-03/04).
>
> **Test de contrat (livré)** : `SecurityContractTest` compare le client au contrat **versionné**
> (`src/test/resources/contracts/security-service.docs.json`, fourni en Inc 6) : la route de
> décision effectivement configurée (`application.yaml`) existe dans le contrat, les champs émis et
> requis correspondent au schéma `AuthorizationDecisionRequest`, aucune référence de service n'est
> envoyée (PRD §10) et les énumérations `scopeType`/`decision` correspondent au contrat.
> **SEC-INT-F-012 / NF-007** et **OPEN-10 / D8** sont ainsi **levés**.
>
> **Exigences** : SEC-INT-NF-006, SEC-INT-F-002, SEC-INT-F-004, SEC-INT-F-005, SEC-INT-F-006,
> SEC-INT-F-008, SEC-INT-F-012, SEC-INT-NF-001, SEC-INT-NF-007 ; PROMPT §5/§6/§7 ; PRD §16.
> Décisions : `DECISIONS.md` — **D-011**, **D-012**.

---

## 7. Bilan final de la Definition of Done (PRD §16)

| Critère DoD | Statut | Preuve |
|---|---|---|
| Les deux services valident localement le JWT avant tout appel Security | **Atteint (PMS)** | `SecurityConfig`, `JwtValidationIT` |
| Le client HTTP transmet le JWT utilisateur sans le modifier | **Atteint** | `SecurityServiceClientWireMockIT` (en-tête identique) |
| Appels centralisés dans un composant dédié et configurable (aucun appel en contrôleur) | **Atteint** | `SecurityServiceClient`/`AuthorizationService` ; revue contrôleurs (§6.5) |
| Les opérations protégées utilisent des codes de permission validés dans le catalogue | **Bloqué (OPEN-05)** | constantes provisoires par module |
| DENY et toutes les erreurs techniques empêchent l'opération métier | **Atteint** | fail closed + IT sans mutation (`SecurityServiceClientWireMockIT`) |
| Les tests couvrent ALLOW, DENY, 401, 403, timeout, 5xx, audience et portée | **Partiel** | §1.3 ; reste *audience Security* (IT-004, OPEN-03/04) |
| Les traces sont corrélées et ne contiennent aucun token | **Partiel** | `CorrelationId` + masquage `Authorization` ; sortie de logs non-JSON (`R-OBS-01`) |
| Le contrat OpenAPI est versionné et vérifié par tests | **Atteint** | `src/test/resources/contracts/security-service.docs.json` + `SecurityContractTest` (Inc 6) |
| Checklist R-ARCH / R-SEC / R-BP cochée ; `INDEX.md` et `DECISIONS.md` à jour | **Atteint** | ce document + `DECISIONS.md` (D-001…D-012) |



