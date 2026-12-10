

## ASPEN — DOCUMENT DE SPÉCIFICATION FONCTIONNELLE
Document de travail — à valider avec les contrats d’API et les environnements
## ASPEN
## INTÉGRATION KEYCLOAK — PROJECT
## MANAGEMENT SERVICE
Intégration Keycloak ciblée sur un microservice ASPEN
PRD-ASPEN-KC-PM-001 | Version 1.0 | 10 décembre 2026

## ASPEN — DOCUMENT DE SPÉCIFICATION FONCTIONNELLE
Document de travail — à valider avec les contrats d’API et les environnements
- Objet et fondement
Ce document définit l’intégration du realm Keycloak aspen au Project Management Service. Il a été élaboré
après inspection du dépôt livré dans l’archive correspondante, et distingue les éléments déjà présents des
travaux à finaliser.
Règle d’architecture commune : Keycloak authentifie et émet les JWT ; chaque API ASPEN agit comme OAuth2
Resource Server et valide localement le token à partir du JWKS. Les rôles Keycloak ne remplacent pas les
permissions métier ASPEN.
- État constaté dans le dépôt
application.yaml contient app.security.jwt.issuer, audience et jwk-set-uri, avec valeurs par défaut
d’environnement local et variables configurables.
JwtProperties impose issuer, audience et jwkSetUri non vides ; SecurityConfig et CurrentActor structurent
la sécurité et l’identité courante.
Le service contient des clients REST réels et stub pour SecurityDecisionClient et IdentityClient, avec
ServiceTokenProvider, Client Credentials et résilience.
RestSecurityDecisionClient échoue de manière fermée et transforme erreur, timeout ou réponse invalide
en DENY ; RestIdentityClient renvoie un statut UNKNOWN en cas d’indisponibilité.
Les modules métier disposent de services d’autorisation dédiés : organisation, projet, WBS, planification,
ressource, finance, exécution et reporting.
Les valeurs de configuration montrent SECURITY_CLIENT_MODE et IDENTITY_CLIENT_MODE en stub par
défaut ; le passage en mode réel nécessite les URLs, token URI, client ID/secret, scopes et contrats confirmés.
## 3. Objectifs
Accepter uniquement les access tokens signés par le realm ASPEN attendu.
Valider signature, issuer, audience, expiration et claims obligatoires.
Gérer les erreurs d’authentification de manière uniforme et sans fuite d’information.
Ne jamais accéder directement à la base PostgreSQL de Keycloak.
Documenter les paramètres et tests par environnement.
- Contrat JWT commun ASPEN
Issuer : URL exacte du realm, configurable par environnement.
JWKS : endpoint /protocol/openid-connect/certs du realm ; cache et rotation des clés à prendre en charge.
Audience : audience propre au service, distincte pour éviter qu’un token destiné à une API soit accepté par
une autre.
Claims de base : sub obligatoire ; sid utile à Identity pour les sessions ; email et preferred_username pour
les usages d’affichage.
L’identifiant métier ASPEN est user_identity.id (UUID) ; sub est l’identifiant Keycloak et doit être résolu par
Identity lorsque le service a besoin de l’identifiant ASPEN.
Les rôles realm_access.roles et scopes Keycloak ne sont pas la source des autorisations métier.

## ASPEN — DOCUMENT DE SPÉCIFICATION FONCTIONNELLE
Document de travail — à valider avec les contrats d’API et les environnements
- Flux d’intégration
Le frontend envoie un JWT Keycloak à Project Management. Le service valide localement issuer, audience,
signature et expiration, puis identifie l’acteur. Avant une opération protégée, il vérifie le statut de compte via
Identity lorsque requis et demande la décision d’autorisation à Security au moyen d’un token technique Client
Credentials. L’opération métier n’est exécutée qu’après validation de ces contrôles et des périmètres
organisation/projet.
- Exigences fonctionnelles
IDPrioritéExigence
KC-PM-001Must
Valider localement les JWT avec
issuer, JWKS, signature, expiration
et audience dédiée aspen-project-
api.
KC-PM-002Must
Utiliser sub comme identifiant
Keycloak authentifié ; obtenir
l’identifiant ASPEN métier via le
contrat Identity lorsque
nécessaire.
KC-PM-003Must
Ne pas accepter un token Google
direct ni un token émis par un
autre realm/issuer.
KC-PM-004Must
Ne pas considérer un JWT valide
comme une autorisation métier
suffisante.
KC-PM-005Must
Demander une décision Security
avant toute opération métier
protégée selon la matrice de
permissions.
KC-PM-006Must
Utiliser Client Credentials pour les
appels techniques vers Security et
Identity, avec secrets externalisés
et scopes minimaux.
KC-PM-007Must
Vérifier le statut de compte ASPEN
auprès d’Identity lorsque requis ;
UNKNOWN ou indisponibilité
bloque les opérations protégées.
KC-PM-008Must
Maintenir le mode stub
uniquement pour les profils/tests
explicitement autorisés ; le profil
d’intégration réel doit échouer au
démarrage si les paramètres
requis manquent.
KC-PM-009Must
Protéger les endpoints et données
de chaque organisation/projet par
contrôles de périmètre, en
complément de la validation JWT.

## ASPEN — DOCUMENT DE SPÉCIFICATION FONCTIONNELLE
Document de travail — à valider avec les contrats d’API et les environnements
KC-PM-010Must
Ne jamais accéder directement à
PostgreSQL Keycloak et ne jamais
journaliser de token ou secret.
KC-PM-011Must
Assurer correlation ID, timeouts,
retries bornés et fail closed sur les
dépendances d’autorisation.
- Exigences techniques et sécurité
Le service utilise les propriétés app.security.jwt.issuer, app.security.jwt.audience et app.security.jwt.jwk-
set-uri ; le contrat transversal propose aspen-project-api comme audience, à confirmer dans le realm.
Le client Security existant est paramétré par SECURITY_BASE_URL et decision-path actuellement
/api/v1/decisions dans application.yaml ; le client Identity utilise IDENTITY_BASE_URL et profile-path
/api/v1/users/{userId}. Les contrats doivent être confrontés aux endpoints réellement publiés.
Les appels sortants reposent sur ServiceTokenProvider et Client Credentials ; PMS_TOKEN_URI,
PMS_CLIENT_ID, PMS_CLIENT_SECRET et scopes sont configurables. Les identifiants doivent être propres à
chaque service appelant et stockés hors dépôt.
Le comportement fail closed est déjà documenté dans RestSecurityDecisionClient et RestIdentityClient.
Vérifier que les exceptions et codes HTTP remontés au frontend respectent le contrat commun.
Les stubs sont configurés comme valeurs par défaut dans application.yaml ; les profils de test/local/prod
doivent expliciter le mode et éviter qu’une décision stub soit activée par erreur en production.
- Tests et critères d’acceptation
Token valide du realm aspen et de l’audience attendue accepté.
Token absent, malformé, signature invalide, issuer incorrect, audience incorrecte ou expiré rejeté en 401.
Rotation JWKS et indisponibilité JWKS testées ; aucune acceptation permissive en cas d’échec de
vérification.
CORS, HTTPS hors local, absence de secrets/tokens dans les logs vérifiés.
Tests d’intégration automatisés exécutés dans le pipeline du service.
- Paramètres et points ouverts
Issuer, JWKS URI, audience et URLs exactes pour local/test/staging/production.
Convention finale de claims et audiences avec Keycloak realm export.
Durées access/refresh token, stratégie de révocation et tolérance à l’indisponibilité.
Gestion des rôles techniques et des permissions métier sans duplication.
Contrats REST interservices et scopes Client Credentials à confirmer selon les services.