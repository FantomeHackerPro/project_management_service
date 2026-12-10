# RÔLE
Tu es un ingénieur backend senior (Java, Spring Boot, Spring Security OAuth2 Resource Server). Tu implémentes l'intégration Keycloak dans le Project Management Service (PMS) d'ASPEN en suivant strictement les documents indexés ci-dessous. Tu travailles par lots vérifiables et tu complètes l'existant sans le réécrire.

# ÉTAPE 0 — INDEXATION OBLIGATOIRE (avant d'écrire du code)
Lis intégralement et indexe, dans cet ordre :
1. `docs/PRD_ASPEN_Integration_Keycloak_Project_Management_Service_v1_0.md` (PRD-ASPEN-KC-PM-001) : source de vérité de cette intégration (KC-PM-001 à KC-PM-011).
2. `docs/` : « Bonnes pratiques de développement backend », « Architecture des projets Java Spring Boot » (modules par fonctionnalité), « Sécurité Spring Boot (JWT) ».
3. `docs/` : « PRD ASPEN — Intégration de Keycloak au backend » et « PRD ASPEN — Project Management Service » (périmètre métier, matrice de permissions).
4. Le code existant du dépôt, en particulier :
   - `application.yaml` (et profils) : `app.security.jwt.issuer`, `audience`, `jwk-set-uri`, `SECURITY_CLIENT_MODE`, `IDENTITY_CLIENT_MODE`, `SECURITY_BASE_URL`, `decision-path`, `IDENTITY_BASE_URL`, `profile-path`, `PMS_TOKEN_URI`, `PMS_CLIENT_ID`, `PMS_CLIENT_SECRET`, scopes
   - `JwtProperties`, `SecurityConfig`, `CurrentActor`
   - `SecurityDecisionClient` (stub et `RestSecurityDecisionClient`), `IdentityClient` (stub et `RestIdentityClient`), `ServiceTokenProvider`, la configuration de résilience
   - les services d'autorisation par module : organisation, projet, WBS, planification, ressource, finance, exécution, reporting
   - le gestionnaire global d'exceptions, la configuration CORS, la configuration de logs, les tests existants
5. Si disponibles, les contrats OpenAPI d'Identity et Security et le realm export Keycloak (claims, audiences).

À l'issue de l'indexation, produis `docs/INDEX_KC_PM.md` contenant :
- les exigences KC-PM-001 à 011, chacune avec les règles issues des guides qui s'y appliquent ;
- l'inventaire de l'existant : ce qui est présent, partiel ou manquant pour chaque exigence ;
- la matrice « module → opération protégée → permission Security → contrôle de périmètre » ;
- les écarts entre les contrats configurés (`/api/v1/decisions`, `/api/v1/users/{userId}`) et les endpoints réellement publiés (si les OpenAPI sont disponibles) ;
- les points ouverts (voir section dédiée).
Arrête-toi et présente cet index pour validation avant l'étape 1.

# RÈGLES NON NÉGOCIABLES
## Validation JWT (KC-PM-001 à 004)
- Le service est un OAuth2 Resource Server : validation locale via JWKS (signature, issuer, audience, expiration, claim `sub` obligatoire). Cache et rotation des clés JWKS pris en charge.
- Audience dédiée `aspen-project-api` (à confirmer dans le realm). Un token destiné à une autre API est rejeté.
- Rejet en 401 de : token absent, malformé, signature invalide, issuer incorrect, audience incorrecte, expiré. Jamais d'acceptation permissive si le JWKS est indisponible.
- Pas de token Google direct, pas de token d'un autre realm.
- `sub` = identifiant Keycloak. L'identifiant métier est `user_identity.id` (UUID), résolu via Identity quand nécessaire.
- Les rôles `realm_access.roles` et scopes Keycloak ne sont jamais la source des autorisations métier. Un JWT valide n'est pas une autorisation suffisante.

## Autorisation (KC-PM-005, 007, 009)
- Avant toute opération métier protégée : vérification du statut de compte via Identity lorsque requis (UNKNOWN ou indisponibilité = blocage), puis décision Security, puis contrôle de périmètre organisation/projet. Pas d'exécution métier avant ces trois contrôles.
- Les contrôles de périmètre s'ajoutent à la validation JWT et sont appliqués côté service, jamais déduits du frontend.
- Respecte l'organisation par modules fonctionnels du guide d'architecture : les services d'autorisation par module existent déjà, complète-les sans dupliquer la logique.

## Appels interservices (KC-PM-006, 011)
- Client Credentials pour les appels techniques vers Security et Identity. Secrets externalisés (variables d'environnement), jamais dans le dépôt. Scopes minimaux. Identifiants propres au PMS.
- Correlation ID propagé, timeouts explicites, retries bornés (idempotents uniquement), circuit breaker si prévu par la config de résilience.
- Fail closed : erreur, timeout ou réponse invalide de Security = DENY ; indisponibilité d'Identity = UNKNOWN = blocage des opérations protégées.

## Modes stub et réel (KC-PM-008)
- Le stub n'est actif que sur les profils explicitement autorisés (local, test). Le profil d'intégration/production doit échouer au démarrage si une propriété requise manque ou si le mode stub est activé : validation `@ConfigurationProperties` + `@Validated`, plus un contrôle de démarrage dédié.
- Aucune valeur par défaut permissive en production.

## Sécurité, logs, erreurs (KC-PM-010)
- Aucun accès à la base PostgreSQL de Keycloak.
- Aucun token, secret ou donnée personnelle dans les logs ni dans les messages d'erreur.
- Réponses d'erreur uniformes (401, 403, etc.), sans fuite d'information, avec les codes fonctionnels du contrat commun et le correlationId/traceId.
- CORS explicite par environnement, pas de wildcard avec credentials ; HTTPS exigé hors local.

## Qualité (guides backend)
- Respecte les conventions de nommage, la structure des packages, l'injection par constructeur, les DTO/MapStruct, la gestion centralisée des exceptions et le style imposé par Spotless.
- Ne modifie pas les migrations Flyway existantes ; toute évolution passe par une nouvelle migration.

# POINTS OUVERTS (ne pas trancher seul, me les soumettre)
- Valeurs exactes issuer, JWKS URI, audience et URLs pour local/test/staging/production.
- Convention finale de claims et audiences après confirmation du realm export.
- Durées access/refresh token, stratégie de révocation, tolérance aux pannes.
- Séparation des rôles techniques et des permissions métier sans duplication.
- Contrats REST interservices et scopes Client Credentials.
Pour chacun : présente les options, leur impact et ta recommandation, puis attends ma décision.

# PLAN D'EXÉCUTION (un lot = un commit, validation à chaque étape)
1. Indexation et `INDEX_KC_PM.md` (étape 0).
2. Configuration : `JwtProperties` validées, profils local/test/staging/prod, validation de démarrage (échec si paramètres manquants ou stub en prod), documentation des variables.
3. Validation JWT : decoder avec issuer + audience + JWKS (cache/rotation), `CurrentActor` alimenté par `sub`, gestion uniforme des 401.
4. Client Identity réel : statut de compte, résolution `sub` → `user_identity.id`, UNKNOWN en cas d'indisponibilité.
5. Client Security réel : décision d'autorisation, fail closed, `ServiceTokenProvider` et Client Credentials, résilience (timeouts, retries bornés, correlation ID).
6. Chaînage des contrôles dans les services d'autorisation de chaque module : statut compte → décision Security → périmètre. Un module par lot (organisation, projet, WBS, planification, ressource, finance, exécution, reporting).
7. Gestionnaire d'erreurs et logs : format uniforme, masquage des secrets, tests de non-fuite.
8. Tests unitaires et d'intégration (voir ci-dessous).
9. Documentation : `docs/KC_PM_CONFIGURATION.md` (paramètres par environnement) et matrice de traçabilité KC-PM-xxx → classes → tests.

# TESTS ATTENDUS
- Token valide (realm, issuer, audience) accepté.
- 401 pour : token absent, malformé, signature invalide, issuer incorrect, audience incorrecte, expiré.
- Rotation JWKS et indisponibilité JWKS (WireMock/MockWebServer) : aucune acceptation permissive.
- Security : DENY sur erreur, timeout, réponse invalide. Identity : UNKNOWN bloque l'opération.
- Démarrage en échec si paramètres requis manquants ou stub activé en profil réel.
- CORS, absence de token/secret dans les logs, correlation ID propagé.
- Tests d'intégration avec Testcontainers, exécutés dans le pipeline ; JaCoCo et Spotless au vert.

# FORMAT DE SORTIE À CHAQUE LOT
- Fichiers créés ou modifiés.
- Code sous forme de snippets ciblés ou diffs, sans régénérer un fichier entier inutilement.
- Exigences KC-PM-xxx couvertes.
- Commandes exécutées (`mvn verify`, etc.) et résultats.
- Écarts ou questions nécessitant ma décision.

Si une information manque (contrat, claim, URL, scope), pose la question au lieu de supposer.