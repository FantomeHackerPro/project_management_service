# INDEX_KC_PM — Index de l'intégration Keycloak du Project Management Service

> ÉTAPE 0 — Indexation obligatoire (PROMPT_INTEGRATION_KEYCLOACK.md).
> Ce document recense : (1) les exigences **KC-PM-001 à 011** avec les règles des guides qui s'y
> appliquent ; (2) l'**inventaire de l'existant** (présent / partiel / manquant) ; (3) la **matrice
> module → opération protégée → permission Security → contrôle de périmètre** ; (4) les **écarts**
> entre les contrats configurés et les endpoints réellement publiés ; (5) les **points ouverts** à
> décision.
>
> **Statut : INDEX À VALIDER avant l'étape 1.** Aucun code n'a été modifié à ce stade.
>
> **Note de mise à jour (intégration Security Service v1.0)** — Dans l'inventaire de l'**étape 0**
> ci-dessous, les classes de décision ont depuis été renommées : `SecurityDecisionClient` →
> `SecurityServiceClient` (`RestSecurityServiceClient` / `StubSecurityServiceClient`) et
> `SecurityDecisionRequest`/`Response` → `AuthorizationDecisionRequest`/`Response`. Les références ont
> été alignées sur la nomenclature courante ; l'analyse d'inventaire reste celle de l'étape 0 (état
> courant décrit dans [KC_PM_TRACEABILITY.md](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/docs/KC_PM_TRACEABILITY.md)).

---

## 0. Sources indexées

| # | Source | Rôle |
|---|---|---|
| 1 | `docs/PRD_ASPEN_Integration_Keycloak_Project_Management_Service_v1_0.md` (PRD-ASPEN-KC-PM-001) | Source de vérité — KC-PM-001 à KC-PM-011 |
| 2 | `docs/PRD_ASPEN_Integration_Keycloak_Backend_v1_0.md` | Exigences KCB-001 à KCB-014 (déjà indexées dans `docs/_index/REQUIREMENTS_INDEX.md`) |
| 3 | `docs/DOCUMENTATION_architecture_spring_boot.md` (ARC-xxx) · `docs/Best practices developpment.md` (BP-xxx) · `docs/DOCUMENTATION_securite_spring_boot.md` (SEC-xxx) | Règles transverses |
| 4 | `docs/PRD_ASPEN_Project_Management_Service_v1_0.md` | Périmètre métier (PMS-xxx) |
| 5 | `docs/_index/REQUIREMENTS_INDEX.md`, `OPEN_QUESTIONS.md`, `MODULES.md`, `DB_MODEL.md`, `TRACEABILITY.md` | Indexation déjà produite (Phase 0 du PROMPT initial) |
| 6 | Code du dépôt (`src/main`, `src/test`), `src/main/resources/application*.yaml` | Inventaire de l'existant |

**Absents du dépôt (recherchés, non trouvés)** : contrat OpenAPI d'Identity, contrat OpenAPI de
Security, realm export Keycloak (`*.json`). Ces absences conditionnent la section 3 (écarts) et
plusieurs points ouverts (section 4).

Règle de priorité des conflits (rappel) : **PRD Keycloak Backend > PRD KC-PM > PRD PMS > guides**.

---

## 1. Exigences KC-PM-001 à 011 — règles applicables & inventaire de l'existant

Légende inventaire : **PRÉSENT** (implémenté et couvert) · **PARTIEL** (implémenté mais incomplet,
ou non câblé) · **MANQUANT** (absent).

### KC-PM-001 — Validation locale des JWT (issuer, JWKS, signature, expiration, audience `aspen-project-api`)

- **Règles applicables** : KCB-001/002/003, SEC-010 (algorithme imposé, `none` refusé), SEC-011
  (signature + expiration + issuer + audience), SEC-001/002/003 (stateless, CSRF off, tout protégé),
  BP-048 (pas de crypto maison), CON-007 (valeurs distinctes par environnement).
- **Existant** : **PRÉSENT**.
  - [SecurityConfig.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/security/SecurityConfig.java#L106-L120)
    : `NimbusJwtDecoder` sur `jwkSetUri`, `SignatureAlgorithm.RS256` imposé, validation issuer + audience.
  - [JwtProperties.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/security/JwtProperties.java#L13-L16)
    : `@Validated`, `issuer`/`audience`/`jwkSetUri` `@NotBlank` (échec au démarrage — BP-042).
  - Tests : [JwtValidationIT.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/test/java/fr/ece/project_management_service/configs/security/JwtValidationIT.java)
    (token valide accepté ; absence, expiré, mauvaise audience, mauvais issuer, clé inconnue, `alg:none` → 401).
- **Écart / manque** :
  - **Audience** : la config par défaut est `${JWT_AUDIENCE:aspen-api}`, alors que KC-PM-001 impose
    `aspen-project-api`. Les tests utilisent `aspen-api`. La valeur exacte reste à arbitrer (PRD KC
    Backend §« audience » : « les valeurs exactes restent à arbitrer »).
  - **Cache et rotation JWKS** : pris en charge par le `JwtDecoder` Nimbus (par défaut), mais
    **non testés** (rotation, indisponibilité JWKS). Le prompt exige des tests WireMock/MockWebServer.

### KC-PM-002 — `sub` = identifiant Keycloak ; identifiant métier `user_identity.id` via Identity

- **Règles applicables** : KCB-004 (mapping des claims), SEC-013, OQ-015 (mapping à valider).
- **Existant** : **PARTIEL**.
  - [CurrentActor.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/security/CurrentActor.java#L25-L33)
    restitue `authentication.getName()` = **`sub`** du JWT.
  - **Tous** les modules utilisent directement ce `sub` comme identifiant métier
    (`creatorUserId`, `ownerUserId`, adhésions, grants).
- **Écart / manque** : la résolution `sub` → `user_identity.id` (UUID ASPEN) via Identity **n'est pas
  faite**. Règle KC-PM-002 non satisfaite tant que cette résolution n'existe pas.

### KC-PM-003 — Pas de token Google direct ni d'un autre realm

- **Règles applicables** : KCB-011, SEC-011.
- **Existant** : **PRÉSENT** (par construction). Un token d'un autre realm/issuer a un `iss` différent →
  rejeté par la validation d'issuer (test `wrongIssuerIsRejectedWith401`). Aucun flux Google n'existe
  dans le PMS.

### KC-PM-004 — Un JWT valide n'est pas une autorisation métier suffisante

- **Règles applicables** : SEC-018 (JWT ≠ autorisation métier), SEC-021 (rôles/scopes techniques ≠
  permissions métier), OQ-027.
- **Existant** : **PARTIEL**.
  - `@EnableMethodSecurity` est activé mais **aucun `@PreAuthorize`** n'est utilisé (aucun rôle
    technique exploité) ; le principe est documenté dans le code et l'index.
- **Écart / manque** : aujourd'hui, un JWT valide + accès au périmètre suffit à exécuter une opération.
  La séparation « identité technique / permission métier » n'est pas matérialisée côté exécution.

### KC-PM-005 — Décision Security avant toute opération métier protégée

- **Règles applicables** : SEC-018/019, KCB-014, BP-040.
- **Existant** : **PARTIEL**.
  - Contrat + implémentations : [SecurityServiceClient.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/security/SecurityServiceClient.java),
    [RestSecurityServiceClient.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/security/RestSecurityServiceClient.java)
    (fail closed → `DENY`), [StubSecurityServiceClient.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/security/StubSecurityServiceClient.java).
  - Câblage : [IntegrationConfig.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/config/IntegrationConfig.java).
  - Tests : `RestSecurityServiceClientTest`, `StubSecurityServiceClientTest`.
- **Écart / manque majeur** : **aucun service métier n'appelle `SecurityServiceClient`** (vérifié par
  recherche : le client n'est référencé que dans le module `integration` et ses tests). La chaîne
  « décision Security → puis exécution » n'est **pas câblée**.

### KC-PM-006 — Client Credentials vers Security/Identity, secrets externalisés, scopes minimaux

- **Règles applicables** : SEC-020, KCB-006, BP-041 (externalisation), BP-043 (pas de secret en dur),
  CON-007.
- **Existant** : **PRÉSENT**.
  - [ClientCredentialsTokenProvider.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/auth/ClientCredentialsTokenProvider.java)
    (flux `client_credentials`, cache token avec marge de 30 s, secret jamais journalisé).
  - Config : `PMS_TOKEN_URI`, `PMS_CLIENT_ID`, `PMS_CLIENT_SECRET`, `scopes` (`app.integration.client-credentials`).
  - Test anti-secret : `HardeningGuardTest.configurationContainsNoHardcodedSecrets`.
- **Écart / manque** : `token-uri`/`client-id`/`client-secret` sont vides par défaut (aucune validation
  au démarrage) ; scopes `security.decide,identity.read` **provisoires** (contrat interservices à
  confirmer — OQ).

### KC-PM-007 — Statut de compte ASPEN via Identity ; UNKNOWN / indisponibilité bloque

- **Règles applicables** : SEC-023, KCB-009, KCB-014.
- **Existant** : **PARTIEL**.
  - [IdentityClient.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/identity/IdentityClient.java),
    [RestIdentityClient.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/identity/RestIdentityClient.java)
    (UNKNOWN fail closed), [AspenAccountStatus.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/identity/AspenAccountStatus.java).
  - Tests : `RestIdentityClientTest`, `StubIdentityClientTest`, `AspenAccountStatusTest`.
- **Écart / manque** : **aucun service métier n'appelle `IdentityClient`** (même constat que KC-PM-005).
  Le statut de compte n'est jamais vérifié avant une opération protégée.

### KC-PM-008 — Stub réservé aux profils autorisés ; le profil réel échoue au démarrage si paramètres manquants

- **Règles applicables** : BP-041/042 (config externalisée + validation au démarrage), CON-007/008.
- **Existant** : **PARTIEL**.
  - `JwtProperties` `@Validated` → échec au démarrage si `issuer`/`audience`/`jwk-set-uri` vides
    (`ConfigValidationTest.failsFastWhenRequiredJwtPropertyIsBlank`).
  - `IntegrationProperties` applique au contraire des **défauts permissifs** (`stub`, `base-url` vide,
    `client-credentials` vides) sans `@Validated` et **sans contrôle de démarrage**.
- **Écart / manque** :
  - **Aucun garde-fou** refusant `mode=stub` (ou paramètres manquants) en profil d'intégration/prod.
  - **Profil `staging` absent** (seuls `local`, `test`, `prod` existent) alors que le prompt cite
    `local/test/staging/prod`.

### KC-PM-009 — Contrôles de périmètre organisation / projet

- **Règles applicables** : SEC-016 (anti-IDOR), SEC-017 (cloisonnement), PMS-NFR-001.
- **Existant** : **PRÉSENT**. Gardes locales par module :
  [OrganizationAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/organisation/services/OrganizationAuthorization.java),
  [ProjectAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/projet/services/ProjectAuthorization.java),
  [WorkItemAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/wbs/services/WorkItemAuthorization.java),
  [PlanificationAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/planification/services/PlanificationAuthorization.java),
  [ResourceAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/ressource/services/ResourceAuthorization.java),
  [FinanceAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/finance/services/FinanceAuthorization.java),
  [ExecutionAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/execution/services/ExecutionAuthorization.java),
  [ReportingAuthorization.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/reporting/services/ReportingAuthorization.java).
  Périmètre projet délégué au contrat inter-modules `ProjectService.isAccessible` (ARC-012/013).

### KC-PM-010 — Pas d'accès à la base Keycloak ; pas de token/secret dans les logs

- **Règles applicables** : KCB-010, KCB-013, SEC-014, BP-037.
- **Existant** : **PARTIEL**.
  - Aucune datasource Keycloak ; `HardeningGuardTest.migrationsOnlyReferenceLocalTables` (interdit toute
    FK vers un service externe).
  - Les clients d'intégration ne journalisent que `exception.getMessage()` (jamais le jeton) ;
    l'audit dispose d'un filtre anti-fuite (`NoSecretLeakTest`).
- **Écart / manque** : pas de **mécanisme de masquage global** des logs applicatifs (cf. OQ-032 volet
  logs, resté à implémenter) ; pas de test de non-fuite pour les **logs d'intégration**.

### KC-PM-011 — Correlation ID, timeouts, retries bornés, fail closed

- **Règles applicables** : SEC-019 (fail closed), BP-036 (correlation ID), BP-040 (resilience).
- **Existant** : **PARTIEL**.
  - [CorrelationIdFilter.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/web/CorrelationIdFilter.java)
    (entrant + renvoyé en réponse).
  - [ResilienceExecutor.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/resilience/ResilienceExecutor.java)
    (retry + circuit breaker), timeouts via `SimpleClientHttpRequestFactory` (connect 1 s, read 2 s).
  - Fail closed : `RestSecurityServiceClient` → `DENY`, `RestIdentityClient` → `UNKNOWN`.
- **Écart / manque** :
  - Le **correlation ID n'est pas propagé** dans les appels sortants (aucun header `X-Correlation-Id`
    posé par les clients `RestClient`).
  - Le retry (max 3) s'applique aussi aux **POST** (décision Security) — cf. règle « retries bornés
    (idempotents uniquement) » à arbitrer.

### Synthèse de l'inventaire

| Exigence | Statut | Nature du manque principal |
|---|---|---|
| KC-PM-001 | PRÉSENT | Audience par défaut ≠ `aspen-project-api` ; tests rotation/indisponibilité JWKS absents |
| KC-PM-002 | PARTIEL | Résolution `sub` → `user_identity.id` non implémentée |
| KC-PM-003 | PRÉSENT | — |
| KC-PM-004 | PARTIEL | Séparation technique/métier non matérialisée à l'exécution |
| KC-PM-005 | PARTIEL | Décision Security non appelée par les services métier |
| KC-PM-006 | PRÉSENT | Validation au démarrage des identifiants techniques à durcir |
| KC-PM-007 | PARTIEL | Statut de compte non vérifié avant opération protégée |
| KC-PM-008 | PARTIEL | Garde-fou stub/prod absent ; profil `staging` absent |
| KC-PM-009 | PRÉSENT | — |
| KC-PM-010 | PARTIEL | Masquage global des logs / test non-fuite intégration |
| KC-PM-011 | PARTIEL | Correlation ID non propagé en sortie ; retry sur POST |

---

## 2. Matrice module → opération protégée → permission Security → contrôle de périmètre

> Les **codes de permission** et **actions** sont **proposés** (défaut remplaçable) : la matrice
> officielle est un point ouvert (OQ-001 ; PRD PMS §18.2). Ils sont exprimés comme valeurs à transmettre
> à Security dans `AuthorizationDecisionRequest.action` (cf. `AuthorizationDecisionRequest`).
> « Périmètre » décrit le contrôle **déjà implémenté** localement (KC-PM-009), qui s'ajoute à la
> décision Security.

| Module | Opération protégée (regroupée) | Action Security (proposée) | Permission (proposée) | Contrôle de périmètre existant |
|---|---|---|---|---|
| organisation | Créer une organisation (`POST /organizations`) | `organization.create` | `ORG_CREATE` | authentifié |
| organisation | Consulter / modifier une organisation (`GET`, `PUT /organizations/{id}`) | `organization.read` / `organization.update` | `ORG_READ` / `ORG_UPDATE` | Owner **ou** membre actif (`requireViewable`) |
| organisation | Inviter un membre (`POST /organizations/{id}/invitations`) | `organization.invitation.create` | `ORG_MEMBER_INVITE` | Owner **ou** grant Admin (`requireOwnerOrPermission`) |
| organisation | Accepter / refuser une invitation (`POST /invitations/{id}/accept|decline`) | `organization.invitation.respond` | — (self-service) | acteur = destinataire (à préciser) |
| organisation | Gérer adhésions (`POST/PUT/DELETE …/memberships`) | `organization.membership.manage` | `ORG_MEMBERSHIP_MANAGE` | Owner **ou** grant Admin |
| organisation | Attribuer/retirer permissions Admin (`POST/DELETE …/permissions`) | `organization.permission.manage` | `ORG_PERMISSION_MANAGE` | **Owner-only** (`requireOwner`) |
| projet | Créer un projet (`POST /projects`) | `project.create` | `PROJECT_CREATE` | membre actif de l'organisation (à préciser) |
| projet | Consulter un projet (`GET /projects/{id}`) | `project.read` | `PROJECT_READ` | créateur **ou** membre actif (`requireViewable`) |
| projet | Modifier / archiver / restaurer / supprimer (`PUT`, `…/archive`, `…/restore`, `DELETE`) | `project.update|archive|delete` | `PROJECT_MANAGE` | **créateur** (`requireCreator`) |
| projet | Gérer les adhésions projet (`POST/PUT/DELETE …/memberships`) | `project.membership.manage` | `PROJECT_MEMBERSHIP_MANAGE` | **créateur** |
| wbs | Éléments WBS : créer / lire / modifier / déplacer / supprimer | `wbs.item.create|read|update|move|delete` | `WBS_EDIT` / `WBS_READ` | accès projet (`ProjectService.isAccessible`) |
| wbs | Jalons : créer / lire / modifier / supprimer | `wbs.milestone.manage` | `WBS_MILESTONE_MANAGE` | accès projet |
| planification | Dépendances (`POST/GET/PUT/DELETE …/dependencies`) | `planning.dependency.manage` | `PLANNING_EDIT` | accès projet |
| planification | Contraintes de dates | `planning.constraint.manage` | `PLANNING_EDIT` | accès projet |
| planification | Calendriers + exceptions | `planning.calendar.manage` | `PLANNING_CALENDAR_MANAGE` | accès projet |
| planification | Baselines (`POST`, `POST …/approve`) | `planning.baseline.manage` / `planning.baseline.approve` | `PLANNING_BASELINE_APPROVE` | accès projet |
| planification | Recalcul planification (`POST …/scheduling/recalculate`) | `planning.schedule.recalculate` | `PLANNING_EDIT` | accès projet |
| ressource | Ressources (`POST/GET/PUT/DELETE …/resources`) | `resource.manage` | `RESOURCE_MANAGE` | accès projet |
| ressource | Affectations (`POST/GET/PUT/DELETE …/assignments`) | `resource.assignment.manage` | `RESOURCE_ASSIGN` | accès projet |
| ressource | Exception de surcharge (`POST …/overload-exceptions`) | `resource.overload.approve` | `RESOURCE_OVERLOAD_APPROVE` | accès projet (`requireOverloadPermission`) |
| ressource | Conflits de charge (lecture) | `resource.load.read` | `RESOURCE_READ` | accès projet |
| finance | Budgets (`POST/GET/PUT/DELETE …/budgets`) | `finance.budget.manage` | `FINANCE_BUDGET_MANAGE` | accès projet |
| finance | Coûts (`POST/GET …/costs`) | `finance.cost.manage` | `FINANCE_COST_MANAGE` | accès projet |
| finance | Écart budgétaire (lecture) | `finance.variance.read` | `FINANCE_READ` | accès projet |
| execution | Mises à jour d'exécution (`POST …/execution-updates`) | `execution.update.create` | `EXECUTION_UPDATE` | accès projet |
| execution | Progression (`GET …/progress`) | `execution.progress.read` | `EXECUTION_READ` | accès projet |
| execution | Écarts (`GET …/variance`) | `execution.variance.read` | `EXECUTION_READ` | accès projet |
| reporting | Vues (`GET …/reports/schedule|progress`) | `reporting.read` | `REPORTING_READ` | accès projet |
| reporting | Export (`GET …/reports/export`) | `reporting.export` | `REPORTING_EXPORT` | accès projet |
| audit | Journal d'audit (`GET …/audit`) | `audit.read` | `AUDIT_READ` | accès projet (`AuditScopeVerifier`) |

**Chaîne cible (KC-PM-005 / 007)** pour chaque ligne : `statut compte ASPEN (Identity)` →
`décision Security (ALLOW/DENY)` → `contrôle de périmètre` → exécution. Aujourd'hui **seul le dernier
maillon existe**.

---

## 3. Écarts — contrats configurés vs endpoints réellement publiés

| Élément | Valeur configurée (dépôt) | Contrat publié | Écart / statut |
|---|---|---|---|
| Security — décision | `POST ${SECURITY_BASE_URL}` + `decision-path=/api/v1/decisions` | **Non fourni** (aucun OpenAPI Security dans le dépôt) | **Non vérifiable** → à confronter dès réception du contrat |
| Identity — profil | `GET ${IDENTITY_BASE_URL}` + `profile-path=/api/v1/users/{userId}` | **Non fourni** (aucun OpenAPI Identity dans le dépôt) | **Non vérifiable** ; sémantique de `{userId}` ambiguë (Keycloak `sub` **ou** `user_identity.id`) |
| Token technique | `POST ${PMS_TOKEN_URI}` (Client Credentials) | Realm export **non fourni** | Endpoint, scopes et audiences à confirmer |
| Audience JWT | défaut `aspen-api` (`${JWT_AUDIENCE}`) | KC-PM-001 : `aspen-project-api` | **Écart de valeur** — à trancher |
| Issuer / JWKS | défaut `https://keycloak.local/realms/aspen` (+`/protocol/openid-connect/certs`) | Realm export **non fourni** | Valeurs par environnement à confirmer |
| Scopes Client Credentials | `security.decide,identity.read` | Contrat interservices non fourni | **Provisoires** |

> Conclusion : **les endpoints et contrats réellement publiés ne sont pas disponibles dans le dépôt**.
> La confrontation prévue par l'étape 0 ne peut pas être menée ; elle reste un point ouvert bloquant
> pour l'étape 4/5 (clients Identity/Security réels).

---

## 4. Points ouverts (à trancher — options, impact, recommandation)

> Format demandé par le prompt : options → impact → recommandation, puis **décision utilisateur**.
> Aucun de ces points n'a été tranché.

| # | Point ouvert | Options | Impact | Recommandation |
|---|---|---|---|---|
| OQ-A | **Valeur d'audience** JWT | (1) `aspen-project-api` (PRD KC-PM) · (2) `aspen-api` (défaut dépôt) | Rejet de tous les jetons si la valeur ne correspond pas au realm | **Option 1** (`aspen-project-api`), alignée sur KC-PM-001, à confirmer via realm export |
| OQ-B | **Issuer / JWKS / URLs** local/test/staging/prod | Valeurs non fournies ; actuellement placeholder `keycloak.local` | Démarrage/validation impossible en réel sans valeurs | Fournir les valeurs par environnement ; sinon conserver placeholders + validation de démarrage |
| OQ-C | **Mapping `sub` ↔ `user_identity.id`** | (1) PMS stocke/compare le `sub` directement · (2) résolution systématique via Identity | Cohérence des données existantes (`creator_user_id` = `sub` aujourd'hui) ; KC-PM-002 impose (2) | Clarifier : qui porte l'identifiant métier ? migration des données existantes ? |
| OQ-D | **Contrats REST interservices** (chemins, payloads, claims) | (1) attendre les OpenAPI · (2) figer un contrat provisoire documenté | Les clients REST ne peuvent être finalisés sans contrat | Fournir les OpenAPI Identity/Security + realm export ; à défaut, valider le contrat provisoire actuel |
| OQ-E | **Séparation rôles techniques / permissions métier** | (1) tout via Security (aucun rôle technique dans le PMS) · (2) `@PreAuthorize` technique minimal + Security métier | Doublon possible de logique (BP/DRY) | **Option 1** : le PMS n'exploite pas les rôles Keycloak ; les permissions métier viennent de Security |
| OQ-F | **Enforcement « stub interdit en profil réel »** | (1) validation `@ConfigurationProperties` + garde de démarrage dédiée · (2) annotation seule | Démarrage en prod avec stub = faille | **Option 1** : `@Validated` sur `IntegrationProperties` + composant de contrôle de démarrage |
| OQ-G | **Profil `staging`** | (1) créer `application-staging.yaml` · (2) se limiter à local/test/prod | Le prompt cite staging ; absence = config manquante | **Option 1** si un environnement staging existe réellement |
| OQ-H | **Retries sur POST (décision Security)** | (1) retry sur toutes les méthodes · (2) retry uniquement sur opérations idempotentes | Rejeu d'un POST non idempotent | **Option 2** (retries bornés aux appels idempotents) ; décision Security = opération de lecture → souvent acceptable, à confirmer |
| OQ-I | **Propagation du correlation ID en sortie** | (1) propager le `X-Correlation-Id` entrant · (2) générer un ID par appel sortant | Traçabilité interservices (KC-PM-011) | **Option 1** |
| OQ-J | **Masquage des secrets/tokens dans les logs** | (1) filtre/convertisseur logs global · (2) revue manuelle | KC-PM-010 non testable sans mécanisme | **Option 1** + test de non-fuite |
| OQ-K | **Durées access/refresh, révocation, tolérance panne** | PRD : hors PMS pour la révocation ; cache JWKS à préciser | Comportement en cas d'indisponibilité JWKS/Identity | Fixer la politique ; défaut actuel = fail closed (jeton non vérifiable → 401) |

---

## 5. Demande de validation

L'indexation est terminée. **Je m'arrête ici** conformément à l'étape 0.

Pour lancer l'**étape 1** (Lot 1 — indexisation déjà faite ; puis **Lot 2 configuration**), il me faut :

1. la **validation de cet index** (périmètre et statuts corrects ?) ;
2. les **décisions** sur les points ouverts ci-dessus (au minimum OQ-A, C, D, F) ;
3. les **contrats** Identity/Security et le **realm export** si disponibles (sinon je poursuis sur les
   contrats provisoires documentés, comme déjà fait dans `integration`).

Sans ces éléments, je ne peux pas supposer de valeurs (règle « ne pas trancher seul » du prompt).
