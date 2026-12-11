# DECISIONS — Intégration ASPEN Security Service

> Journal des arbitrages actés pour l'intégration du **Security Service** dans
> `aspen-project-management-service` (PMS), conformément au
> `docs/PROMPT_integration_security_service.md` et au
> `docs/PRD_ASPEN_Integration_Security_Service_Identity_Project_Management_v1.0.md` (PRD §1 : le PRD
> prévaut sur les guides).
>
> Chaque décision est datée, rattachée aux exigences/points ouverts concernés et **remplace** les
> hypothèses de la Phase 0 (`docs/INDEX_INTEGRATION_SECURITY.md`) lorsqu'elle est actée.

---

## D-001 — Conserver le module `integration` (réponse à C-02)

- **Statut** : acté (Incrément 1).
- **Décision** : le module fonctionnel existant `integration` (`integration/security`,
  `integration/identity`, `integration/authorization`, `integration/auth`, `integration/config`,
  `integration/resilience`) **reste** le point d'entrée des clients sortants inter-services. Aucun
  module racine `security` n'est créé.
- **Justification** : ARC-001 / ARC-013 (un module = un package fonctionnel) ; le module couvre déjà
  exactement le rôle décrit par le PROMPT §3.
- **Impact** : les nouveaux composants Security vivent sous `integration/security` ; les énumérations
  partagées par ≥ 2 modules vivent sous `enums` (ARC-003).

## D-002 — Transmettre le JWT utilisateur entrant (option B, réponse à C-01)

- **Statut** : acté (Incrément 1).
- **Décision** : le flux de **décision d'autorisation** transmet le **JWT utilisateur entrant tel
  quel** (fourni par `configs/security/CurrentAccessToken`), **jamais** un jeton de service. Aucun
  appel Client Credentials n'est effectué pour ce flux (PRD §4 / §10).
- **Portée** : les identités techniques (`app.integration.client-credentials.*`,
  `ServiceTokenProvider`) restent cantonnées aux appels **Identity**, dont le contrat est distinct.
- **Exigences** : SEC-INT-F-001, SEC-INT-F-002, SEC-INT-F-003.

## D-003 — Route d'appel alignée sur le PRD (réponse à C-03)

- **Statut** : acté (Incrément 1).
- **Décision** : la route par défaut devient `POST /api/v1/authorization/decisions` (PRD §6.1),
  appliquée dans `IntegrationProperties.Security.defaults()` **et** dans `application.yaml`
  (`app.integration.security.decision-path`). L'ancienne valeur `/api/v1/decisions` est abandonnée.
- **Exigences** : SEC-INT-F-001, SEC-INT-NF-005.

## D-004 — Corps de requête conforme au PRD §6.2 (réponse à C-04/C-10)

- **Statut** : acté (Incrément 1).
- **Décision** : le corps est **exactement** le schéma PRD :
  `actorId`, `action`, `resourceType`, `resourceId`, `scopeType` (`PLATFORM|ORGANIZATION|PROJECT`),
  `scopeId`, `context` (`object<string,string>`). **Aucun** champ `clientService` n'est ajouté (PRD
  §10 : le service appelant est déduit du JWT). Les anciens champs
  `actorUserId/organizationId/projectId` sont abandonnés.
- **Validation** : `@NotBlank`/`@Size` sur les champs requis + **cohérence
  `scopeType`/`scopeId`** vérifiée dans le constructeur compact du record (`IllegalArgumentException`) —
  obligatoire pour `ORGANIZATION`/`PROJECT`, interdit pour `PLATFORM`. Ce choix évite tout getter de
  validation sérialisé dans le corps sortant.
- **Mapping PMS → Security** (`AuthorizationChain`) : `PROJECT` prime sur `ORGANIZATION` quand les
  deux contextes existent ; l'absence de contexte métier donne `PLATFORM` sans `scopeId` ;
  `context` est construit à partir des attributs d'évaluation (valeurs absentes écartées).
- **Exigences** : SEC-INT-F-005, SEC-INT-F-010, IT-008.

## D-005 — Réponse interprétée de façon stricte (réponse à C-05)

- **Statut** : acté (Incrément 1).
- **Décision** : la réponse est lue **brute** (`AuthorizationDecisionResponse` : `decision`,
  `decisionId`, `reasonCode`, `policyVersion`, `evaluatedAt`, `correlationId`). Seule la valeur
  littérale `ALLOW` (comparaison insensible à la casse) autorise la poursuite ;
  absent/inconnu/illisible ⇒ `DENY`. `decisionId`/`reasonCode` sont **journalisés**, jamais exposés
  au client.
- **Exigences** : SEC-INT-F-009, SEC-INT-F-008.

## D-006 — Fail closed généralisé

- **Statut** : acté (Incrément 1), **partiellement remplacé par D-008** (Incrément 3) pour la partie
  « échec technique ⇒ `DENY` » : les échecs techniques produisent désormais une erreur 503
  (`AuthorizationUnavailableException`) et non un `DENY` 403. Le principe d'absence de repli
  permissif et d'absence de cache reste en vigueur.
- **Décision** : toute indisponibilité, expiration de délai, erreur HTTP, réponse vide/invalide ou
  décision inconnue se traduit par un refus (aucun repli permissif). Côté chaîne métier, tout refus
  lève `AccessDeniedException` (403) via `AuthorizationChain`.
- **Exigences** : SEC-INT-F-008, SEC-INT-NF-001, SEC-INT-NF-002.

---

## D-007 — Résolution de l'`actorId` centralisée (Incrément 2)

- **Statut** : acté (Incrément 2).
- **Décision** : créer un point unique `ActorIdResolver` (interface +
  `IdentityActorIdResolver` `@Service`) qui dérive l'`actorId` du **sujet du JWT déjà validé**
  (`sub`) et de sa **correspondance Identity**, avec repli documenté sur le `sub` tant que le
  contrat Identity n'expose pas l'identifiant métier (OQ-002 / OQ-B / OQ-C). `AuthorizationChain` ne
  contient plus cette logique.
- **Alternative écartée** : conserver la résolution inline dans `AuthorizationChain` (non testable
  isolément, aucun point d'extension) ; ou faire résoudre l'identité par le resolver lui-même
  (second appel Identity redondant sur chaque opération protégée).
- **Point d'extension OPEN-01** : le choix du claim de référence est isolé dans cette seule
  implémentation ; il n'est **pas tranché** par la présente décision.
- **Validation JWT locale (SEC-INT-F-003)** : aucun changement de code n'a été nécessaire. Le
  décodeur de production (`SecurityConfig#jwtDecoder`) valide déjà signature JWKS, algorithme RS256
  imposé, `iss`, `aud`, `exp`, `nbf` et la présence de `sub` ; ces comportements étaient déjà couverts
  par `JwtValidationIT` et `JwtDecoderLifecycleTest`. Seul le cas **`nbf` dans le futur** manquait et
  a été ajouté.
- **Exigences** : SEC-INT-F-003, SEC-INT-F-004, IT-007.

---

## D-008 — Décision stricte et fail closed par exception dédiée (Incrément 3)

- **Statut** : acté (Incrément 3).
- **Décision** : l'interprétation de la réponse Security est **stricte** et distinguée du refus
  métier :
  - `200` + `decision == "ALLOW"` (littéral, insensible à la casse) ⇒ poursuite de l'opération ;
  - `decision == "DENY"` explicite ⇒ `AccessDeniedException` (**403**) ;
  - **tout le reste** — décision absente/inconnue, schéma inattendu, JSON invalide, `400`, `401`,
    `403`, `404`, `409`, `429`, `5xx`, expiration de délai, erreur réseau, absence de jeton
    utilisateur — lève `AuthorizationUnavailableException` (`ErrorCode.DEPENDENCY_UNAVAILABLE` ⇒
    **503**), sans jamais accorder de droit.
- **Alternative écartée** : convertir toute indisponibilité en `DENY` (comportement de l'Incrément
  1, D-006). Ce repli **masque** une panne d'un service de sécurité derrière un refus d'autorisation
  et empêche un diagnostic correct (« 403 = refus de droit » vs « 503 = décision indisponible »).
  Le PRD §11 autorise explicitement une **erreur technique contrôlée (503 possible)** ; cette
  distinction est retenue.
- **Interprétation** : `Decision.fromValue(String)` retourne `Optional.empty()` pour toute valeur non
  littéralement `ALLOW`/`DENY` (jamais de valeur par défaut permissive). L'ancien `parse(...)` qui
  retombait sur `DENY` est supprimé.
- **Centralisation** : l'appel de décision est encapsulé dans `AuthorizationService.requirePermission(...)`
  (`integration/authorization`), qui **remplace** `AuthorizationChain` ; les 8 gardes métier
  (`organisation`, `projet`, `wbs`, `planification`, `execution`, `ressource`, `finance`,
  `reporting`) délèguent à cette interface. Aucun appel HTTP à Security n'est fait dans un
  contrôleur (R-ARCH-05).
- **Handler d'erreurs** : aucun handler supplémentaire n'est nécessaire. `AuthorizationUnavailableException`
  étend `BusinessException`, déjà traduite par `configs/error/GlobalExceptionHandler` via
  `ErrorCode.status()` ; `AccessDeniedException` continue d'être traduite en 403 JSON par la chaîne
  de sécurité (`RestAccessDeniedHandler`). Le format d'erreur reste `ApiError` (uniforme).
- **Supersède** : **D-006**, pour la seule partie « échec technique ⇒ `DENY` » (D-006 reste valable
  pour l'absence de repli permissif et l'absence de cache).
- **Exigences** : SEC-INT-F-005 à F-008, SEC-INT-NF-001, IT-002, IT-005, IT-006, IT-011.

## D-009 — Observabilité : instrumenter le client réel et masquer l'en-tête `Authorization` (Incrément 4)

- **Statut** : acté (Incrément 4).
- **Contexte** : SEC-INT-NF-002 (latence p50/p95/p99), SEC-INT-NF-004 (aucun jeton/secret dans les
  logs) et SEC-INT-NF-008 (logs/métriques sans bearer) exigeaient une instrumentation et un
  durcissement de la journalisation.
- **Décision (métriques)** : le `Timer` Micrometer `aspen.security.decision` est posé **dans
  `RestSecurityServiceClient`**, autour de l'appel déjà enveloppé par la résilience. Tags :
  `outcome = ALLOW | DENY | UNAVAILABLE` et `error = NONE | TIMEOUT | OTHER`. Les percentiles
  p50/p95/p99 sont déclarés par configuration
  (`management.metrics.distribution.percentiles.aspen.security.decision`) et exposés par Actuator.
- **Alternative écartée (métriques)** : instrumenter chaque contrôleur/garde métier. Cela
  dupliquerait la mesure (une décision par appel) et couplerait l'observabilité au métier ; la
  mesure au point d'appel unique (le client) reste exacte et couvre aussi le mode stub par symétrie
  logique.
- **Décision (percentiles en test)** : le calcul des percentiles est obtenu par un `MeterFilter`
  (`MeterFilter.configure`), qui est **le mécanisme utilisé par Spring Boot** pour
  `management.metrics.distribution.percentiles`. Alternative écartée : configurer un `SimpleConfig`
  de registre de test via `distributionStatisticConfig()` — cette surcharge **n'existe pas** dans la
  version de Micrometer du projet (compilation échouée), et ne reflète pas la voie de production.
- **Décision (logs)** : le log de succès est **structuré** (`decision`, `decisionId`, `reasonCode`,
  `action`, `resourceType`, `resourceId`, `scopeType`, `correlationId`) et **n'expose jamais
  `actorId`** ; le log d'échec (fail closed) reste **sans jeton**. Deux tests vérifient l'absence de
  fuite du JWT au **succès** comme à l'**échec** (exception, chaîne de causes et sortie de logs).
- **Décision (masquage)** : `MaskingConverter` masque la valeur d'un en-tête `Authorization` **même
  sans schéma `Bearer`** (motif `AUTHORIZATION_HEADER` appliqué en premier), en plus des motifs
  `Bearer`, JWT et affectations sensibles existants. Alternative écartée : se fier aux seuls motifs
  `Bearer`/JWT — un jeton opaque ou un séparateur/casse inattendu passerait au travers.
- **Périmètre** : la sortie de logs reste **non-JSON** (`R-OBS-01`) et le mécanisme de masquage
  **transverse** (`SEC-014`, OQ-032) demeure ouvert ; cet incrément couvre la journalisation
  applicative du module.
- **Exigences** : SEC-INT-F-009, SEC-INT-F-010, SEC-INT-NF-002, NF-004, NF-008 ; IT-013.

---

## D-010 — Branchement des points de contrôle métier (Incrément 5)

- **Statut** : acté (Incrément 5).
- **Décision** : chaque **opération métier protégée** franchit la chaîne d'autorisation via la garde
  de son module : `*Authorization.requireAuthorized(action, resourceType, resourceId, organizationId
  [, projectId])` délègue à `AuthorizationService.requirePermission(...)` (PRD §9 ; SEC-INT-F-005).
  L'appel est effectué **au début** de la méthode métier, **avant toute mutation** ; le **contrôle
  de périmètre** local (propriétaire / membre actif / créateur) reste le **troisième maillon**,
  appliqué après (KC-PM-009).
- **Construction de la portée** (jamais depuis le frontend, PRD §9) — cf. `AuthorizationRequestFactory` :
  - **PLATFORM** (sans `scopeId`) : création d'organisation, et listings non contextualisés
    (`organization.read`, `project.read` de liste) ;
  - **ORGANIZATION** : création de projet (contexte `organizationId` déclaré) et toute opération
    d'organisation (invitations, adhésions, permissions) ;
  - **PROJECT** : projet (lecture/modification/archivage/restauration/suppression, adhésions projet),
    `wbs`, `planification`, `ressource`, `finance`, `execution`, `reporting`.
- **Action et `resourceType`** : constantes privées **dans chaque provider** (un seul endroit par
  module à faire évoluer, p. ex. `ORGANIZATION`, `PROJECT`, `WBS_ITEM`, `RESOURCE_ASSIGNMENT`,
  `FINANCE_BUDGET`, `EXECUTION_UPDATE`, `REPORTING_EXPORT`). Les valeurs restent **provisoires** tant
  que le catalogue de permissions n'est pas figé (OPEN-05).
- **Ordre appliqué** : (1) statut du compte ASPEN (Identity) → (2) décision Security (ALLOW/DENY,
  fail closed) → (3) périmètre local ; toute interruption empêche l'exécution de l'opération.
- **Exception documentée — lecture de l'audit projet** (`GET /projects/{id}/audit`) : reste protégée
  par le **seul périmètre** projet (`AuditScopeVerifier` → `ProjectAuthorization.requireProject` /
  `requireViewable`), **sans** appel à `AuthorizationService`. Justification : lecture dont la portée
  projet est déjà garantie anti-IDOR (SEC-016/017) ; un éventuel `audit.read` dans le catalogue
  Security reste à confirmer (OPEN-05). Cette exception est isolée dans `AuditServiceProvider`.
- **Alternative écartée** : appeler `SecurityServiceClient`/`AuthorizationService` **directement
  depuis un contrôleur** (interdit — R-ARCH-05) ; ou **reconstruire la portée depuis des entrées
  clientes** (interdit — PRD §9).
- **Exigences** : SEC-INT-F-005, SEC-INT-NF-005 ; PRD §9, §10 ; KC-PM-005, KC-PM-007, KC-PM-009.

## D-011 — Tests d'intégration HTTP via WireMock (Incrément 6)

- **Statut** : acté (Incrément 6).
- **Décision** : les tests d'intégration du **client Security réel** s'exécutent contre un **serveur
  HTTP simulé WireMock** (`org.wiremock:wiremock-standalone`, port **dynamique**, dépendance de
  **test** uniquement). Le mode réel du seul client Security est activé par propriété
  (`app.integration.security.mode=rest` + `base-url` → WireMock) tandis qu'**Identity reste en stub**
  (profil de test) : l'appel sortant traverse ainsi réellement la pile HTTP jusqu'à un socket TCP,
  dans la chaîne complète *contrôleur → garde métier → `AuthorizationService` →
  `RestSecurityServiceClient`*. Classe : `SecurityServiceClientWireMockIT`.
- **Justification** : PROMPT §6 / SEC-INT-NF-006 exigent des tests d'intégration « WireMock /
  MockWebServer » ; les tests unitaires fondés sur `MockRestServiceServer` ne traversent pas de socket
  ni la sérialisation HTTP réelle. WireMock complète (sans remplacer) `RestSecurityServiceClientTest`
  (unitaire) et les `*SecurityDecisionChainIT` (stub `DENY`).
- **Périmètre couvert (IT)** : IT-001 (ALLOW ⇒ opération exécutée + mutation vérifiée en base), IT-002
  (DENY ⇒ 403, **sans** mutation), IT-005 (503/429/500 ⇒ 503 `DEPENDENCY_UNAVAILABLE`, sans mutation),
  IT-006 (réponse tardive > dépassement de délai de lecture ⇒ 503, **même** si le corps tardif vaut
  `ALLOW`), IT-007 (`actorId` = sujet du JWT validé, jamais un en-tête client forgé), IT-008 (portée
  `PROJECT` **cohérente** construite depuis les faits métier), IT-010 (aucun cache permissif : la
  décision suivante reflète une révocation), IT-011 (JSON invalide ⇒ fail closed), IT-012 (en-tête
  `Authorization` et corrélation `X-Correlation-Id` transmis **à l'identique**).
- **Contrainte d'IT-008** : la portée **incohérente** (`scopeType=PROJECT` sans `scopeId`) est
  **impossible à produire** de bout en bout — la validation du DTO la rejette dès la construction
  (`AuthorizationDecisionRequestTest`) ; l'IT prouve donc la **cohérence** de la portée construite
  côté serveur (complémentaire, non redondant).
- **Alternative écartée** : `MockWebServer`/`MockRestServiceServer` seul (pas de socket réel) ; ou
  surcharger le bean `SecurityServiceClient` par un mock Spring (court-circuiterait la configuration
  réelle `RestSecurityServiceClient` et le câblage `IntegrationConfig`, objet même du test).
- **Scénarios non couverts ici** : IT-003/IT-004 (validation JWT locale — `JwtValidationIT`) ;
  IT-009 (isolation inter-organisation/inter-projet — `*RestControllerIT`) ; IT-013 (non-fuite de
  jeton — `NoSecretLeakTest`/`MaskingConverterTest`/`RestSecurityServiceClientTest`) ; IT-014 (hors
  `SERVICE_CIBLE`). Le **test de contrat** `SecurityContractTest` fait l'objet de la décision
  **D-012**.
- **Exigences** : SEC-INT-NF-006, SEC-INT-F-002, SEC-INT-F-004, SEC-INT-F-005, SEC-INT-F-006,
  SEC-INT-F-008, SEC-INT-NF-001, SEC-INT-F-009 (IT-012) ; PROMPT §6/§7 ; PRD §16.

## D-012 — Contrat OpenAPI versionné et test de contrat (Incrément 6)

- **Statut** : acté (Incrément 6) — lève **OPEN-10** et le critère **D8**.
- **Décision** : le contrat OpenAPI du Security Service (`docs.json`, OpenAPI 3.1.0, « ASPEN
  Security Service API », v1) est **versionné dans le dépôt** sous
  `src/test/resources/contracts/security-service.docs.json` (copie inchangée du fichier fourni). Un
  **test de contrat** sans contexte Spring (`SecurityContractTest`) compare le client à ce contrat.
- **Justification** : DoD « Le contrat OpenAPI est versionné et vérifié par tests »
  (**SEC-INT-F-012 / NF-007**) ; le contrat fourni est désormais disponible (OPEN-10).
- **Assertions couvertes** (6) : (1) la route de décision **effectivement configurée**
  (`application.yaml` → `app.integration.security.decision-path`) existe dans le contrat et expose un
  `POST` avec `requestBody` ; (2) tout champ **émis** par `AuthorizationDecisionRequest` est déclaré
  au schéma homonyme ; (3) tout champ **requis** par le contrat est toujours émis par le client ;
  (4) aucune référence de service n'est envoyée dans le corps (`clientService`/`service`… — PRD
  §6.2/§10) ; (5) l'énumération `scopeType` du contrat = `ScopeType` du PMS ; (6) l'énumération
  `decision` du contrat = `Decision` du PMS.
- **Alternative écartée** : embarquer un **validateur OpenAPI complet** (swagger-parser / networknt)
  — dépendance lourde (et nouvelle) pour un unique point d'appel ; des assertions structurelles
  ciblées (Jackson 3 + AssertJ) suffisent, restent lisibles et couvrent les risques réels de dérive
  (route, champs, énumérations).
- **Limite assumée** : le test vérifie la **compatibilité structurelle**, pas le comportement du
  serveur Security déployé ; la correspondance « contrat versionné ↔ build déployé » reste un
  processus (recorrélation à chaque livraison Security).
- **Exigences** : SEC-INT-F-012, SEC-INT-NF-007 ; PROMPT §6/§7 ; PRD §7/§13/§16/§19 ; OPEN-10.

---

## Reportés (non tranchés)

| # | Sujet | Raison du report |
|---|---|---|
| `ReasonCode` | Énumération des codes de raison stables (PRD §6.3) | Vocabulaire non figé ; `reasonCode` reste une `String` brute en attendant |
| N/A | `SecurityClientConfiguration` dédié (TLS, timeouts) | Les timeouts sont portés par `IntegrationConfig` ; un bean dédié reste à évaluer si le contrat TLS l'exige |
| OPEN-05 | Catalogue de permissions / `PermissionCodes` | Non requis pour le socle ; à traiter à l'incrément de branchement métier |
