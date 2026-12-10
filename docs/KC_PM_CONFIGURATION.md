# KC_PM_CONFIGURATION — Configuration de l'intégration Keycloak (PMS)

> Lot 2 « Configuration » du plan d'exécution (`PROMPT_INTEGRATION_KEYCLOACK.md`).
> Documente les **variables par environnement**, les **valeurs par défaut sûres** et les
> **contrôles de démarrage** (validation `@ConfigurationProperties` + garde de démarrage dédiée).
>
> Couvre KC-PM-001 (validation JWT), KC-PM-008 (profil réel + stub interdit hors local/test),
> KC-PM-010 (aucun secret journalisé) et s'appuie sur BP-041/BP-042 (config externalisée validée),
> SEC-012 (HTTPS hors local), SEC-004 (CORS restrictif).

---

## 1. Fichiers de configuration

| Fichier | Rôle |
|---|---|
| [application.yaml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/application.yaml) | Base commune, valeurs par défaut sûres, profil par défaut `local` |
| [application-local.yaml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/application-local.yaml) | Postgres local, logs `DEBUG` (stub autorisé) |
| [application-test.yaml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/application-test.yaml) | CI/tests (stub autorisé) |
| [application-staging.yaml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/application-staging.yaml) | Intégration réelle, HTTPS exigé, **stub interdit** |
| [application-prod.yaml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/application-prod.yaml) | Production, HTTPS exigé, **stub interdit** |

Profil par défaut : `local` (`spring.profiles.default=local`).

---

## 2. Variables d'environnement

### 2.1 Validation des JWT (KC-PM-001)

| Variable | Propriété | Défaut | Obligatoire |
|---|---|---|---|
| `JWT_ISSUER` | `app.security.jwt.issuer` | `https://keycloak.local/realms/aspen` | Oui (non vide) |
| `JWT_AUDIENCE` | `app.security.jwt.audience` | `aspen-project-api` | Oui (non vide) |
| `JWT_JWK_SET_URI` | `app.security.jwt.jwk-set-uri` | `…/realms/aspen/protocol/openid-connect/certs` | Oui (non vide) |

Portées par [JwtProperties.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/security/JwtProperties.java)
(`@Validated` + `@NotBlank`) : le contexte échoue au démarrage si l'une des trois valeurs est absente.

> **Audience** : `aspen-project-api` retenue (décision OQ-A, alignée sur KC-PM-001). À confirmer via
> le realm export (OQ-B).

### 2.2 Intégration Identity / Security (KC-PM-005/007/008)

| Variable | Propriété | Défaut | Rôle |
|---|---|---|---|
| `SECURITY_CLIENT_MODE` | `app.integration.security.mode` | `stub` | `stub` (contrat non finalisé) ou `rest` |
| `SECURITY_BASE_URL` | `app.integration.security.base-url` | *(vide)* | Base URL du service Security |
| `SECURITY_STUB_DECISION` | `app.integration.security.stub-decision` | `DENY` | Décision du stub (fail closed) |
| `IDENTITY_CLIENT_MODE` | `app.integration.identity.mode` | `stub` | `stub` ou `rest` |
| `IDENTITY_BASE_URL` | `app.integration.identity.base-url` | *(vide)* | Base URL du service Identity |
| `IDENTITY_STUB_STATUS` | `app.integration.identity.stub-status` | `INACTIVE` | Statut du stub (fail closed) |

Référence : [IntegrationProperties.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/config/IntegrationProperties.java),
[IntegrationConfig.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/config/IntegrationConfig.java).

### 2.3 Identité de service — Client Credentials (KCB-006 / SEC-020)

| Variable | Propriété | Défaut | Rôle |
|---|---|---|---|
| `PMS_TOKEN_URI` | `app.integration.client-credentials.token-uri` | *(vide)* | Endpoint `token_endpoint` Keycloak |
| `PMS_CLIENT_ID` | `app.integration.client-credentials.client-id` | *(vide)* | Client technique du PMS |
| `PMS_CLIENT_SECRET` | `app.integration.client-credentials.client-secret` | *(vide)* | Secret (jamais journalisé — KC-PM-010) |
| — | `app.integration.client-credentials.scopes` | `security.decide,identity.read` | Scopes demandés (provisoires — OQ-D) |

> **Cohérence imposée** (BP-042) : `token-uri`, `client-id` et `client-secret` doivent être **tous
> renseignés ou tous absents**. Une configuration partielle fait échouer le démarrage
> (`isClientCredentialsConsistent()` dans `IntegrationProperties`).

### 2.4 Durcissement transport / CORS (SEC-004 / SEC-012)

| Variable | Propriété | Défaut | Rôle |
|---|---|---|---|
| `SECURITY_REQUIRE_HTTPS` | `app.security.require-https` | `false` (`true` en staging/prod) | Exige HTTPS hors local |
| — | `app.security.hsts-max-age-seconds` | `31536000` | Durée HSTS (1 an) |
| `CORS_ALLOW_CREDENTIALS` | `app.security.cors.allow-credentials` | `false` | Identifiants CORS |
| `APP_SECURITY_CORS_ALLOWED_ORIGINS` | `app.security.cors.allowed-origins` | *(vide — aucune origine)* | Liste explicite, **joker `*` refusé avec credentials** |

### 2.5 Base de données (profils staging/prod)

| Variable | Propriété |
|---|---|
| `DB_URL` | `spring.datasource.url` |
| `DB_USER` | `spring.datasource.username` |
| `DB_PASSWORD` | `spring.datasource.password` |

### 2.6 Journalisation et masquage des secrets (KC-PM-010)

Le format de log est défini une seule fois, dans
[logback-spring.xml](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/resources/logback-spring.xml) :

```
%clr(%d{yyyy-MM-dd HH:mm:ss.SSS}){faint} %clr(%5p) %clr([%X{correlationId:-}]){magenta} %clr(---){faint} %clr([%15.15t]){faint} %clr(%-40.40logger{39}){cyan} %clr(:){faint} %maskedMsg%n%wEx
```

- **Identifiant de corrélation** : `%X{correlationId:-}` (MDC posé par `CorrelationIdFilter` ; `-` si
  absent) — traçabilité KC-PM-011. Le même identifiant est **propagé aux appels sortants** vers
  Identity et Security via l'en-tête configuré par `app.correlation-id.header` (défaut
  `X-Correlation-Id`), afin de corréler bout en bout la chaîne d'autorisation.
- **Masquage des secrets** : le mot-clé `%maskedMsg` applique
  [MaskingConverter.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/configs/logging/MaskingConverter.java),
  qui remplace par `***` tout jeton précédé de `Bearer`, tout JWT compact (`eyJ…`) et toute
  affectation de champ sensible (`client_secret`, `password`, `token`, `api_key`, `credential`…).

Les **niveaux** restent pilotés par les propriétés `logging.level.*` des `application-*.yaml`
(aucune variable d'environnement supplémentaire). Le masquage s'applique au **message formaté** ;
la pile d'exception rendue par `%wEx` n'est pas réécrite (limite signalée — extension possible via un
convertisseur `ThrowableProxy` dédié).

---

## 3. Contrôles de démarrage (KC-PM-008)

Trois niveaux complémentaires, tous **fail closed** :

1. **`@Validated` + `@NotBlank`** sur `JwtProperties` — absente d'une valeur ⇒ échec au démarrage.
2. **`@Validated` + `@AssertTrue`** sur `IntegrationProperties` — identifiants techniques partiels ⇒
   échec sur **tous** les profils.
3. **`IntegrationStartupValidator`** (garde de démarrage dépendante du profil) —
   voir [IntegrationStartupValidator.java](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/src/main/java/fr/ece/project_management_service/integration/config/IntegrationStartupValidator.java).

Règles du garde de démarrage :

- Profils où le **stub est autorisé** : `local`, `test` (constante `STUB_ALLOWED_PROFILES`). Aucun
  autre contrôle n'est appliqué sur ces profils.
- Hors `local`/`test` (`staging`, `prod`, ou tout autre profil), le démarrage **échoue** si :
  - `app.integration.security.mode` ≠ `rest` ou `app.integration.identity.mode` ≠ `rest` ;
  - `security.base-url` ou `identity.base-url` est vide ;
  - `token-uri`, `client-id` ou `client-secret` est vide ;
  - `client-credentials.scopes` est vide.

> Conséquence pour le profil par défaut : `local` est le profil par défaut
> (`spring.profiles.default=local`), donc un lancement sans profil explicite autorise le stub. Un
> lancement `--spring.profiles.active=prod` (ou `staging`) **sans** paramétrage réel ne démarre pas.

### Tableau récapitulatif par environnement

| Contrôle | local | test | staging | prod |
|---|---|---|---|---|
| Stub Identity/Security autorisé | ✅ | ✅ | ❌ (interdit) | ❌ (interdit) |
| `require-https` | non | non | oui | oui |
| `forward-headers-strategy` | — | — | `framework` | `framework` |
| Client Credentials requis | non | non | **oui** | **oui** |
| JWT issuer/audience/JWKS requis | oui | oui | oui | oui |

---

## 4. Politique « stub »

- Le mode `stub` est un **défaut documenté** uniquement parce que les contrats REST Identity/Security
  ne sont pas finalisés (CON-008 / OQ-002 / OQ-D).
- Les stubs sont **fail closed par défaut** : décision `DENY`, statut `INACTIVE` (`application.yaml`).
- Depuis le câblage de la chaîne d'autorisation (lot 6 / KC-PM-005/007), les profils `local` et
  `test` **surchargent** ces valeurs (`ACTIVE` / `ALLOW`) pour que les flux restent exécutables : ce
  sont les deux seuls profils où le stub est autorisé.
- Le stub est **structurellement interdit** dès qu'un profil différent de `local`/`test` est actif.

---

## 5. Points ouverts liés à la configuration

| # | Point | Statut |
|---|---|---|
| OQ-A | Valeur d'audience JWT | **Tranché** : `aspen-project-api` |
| OQ-B | Issuer / JWKS / URLs par environnement | En attente du realm export |
| OQ-D | Contrats REST interservices (chemins, scopes) | **Contrat provisoire** retenu |
| OQ-F | Enforcement « stub interdit hors local/test » | **Implémenté** (garde de démarrage) |
| OQ-G | Profil `staging` | **Créé** (`application-staging.yaml`) |

> Détail complet des points ouverts : section 4 de [INDEX_KC_PM.md](file:///c:/Users/LENOVO%20T14S/Desktop/project-management-service/docs/INDEX_KC_PM.md).

---

## 6. Vérification

```powershell
.\mvnw.cmd spotless:apply
.\mvnw.cmd verify
```

Couverture du lot : `JwtProperties` (`@NotBlank`), cohérence `IntegrationProperties`
(`IntegrationPropertiesTest`), garde de démarrage
(`IntegrationStartupValidatorTest` : stub autorisé en local/test ; échec en prod/staging ; échec en
mode `rest` incomplet), câblage `IntegrationConfigTest`, validation JWT de bout en bout
(`JwtValidationIT`), masquage des secrets (`MaskingConverterTest` — 8 cas : Bearer, JWT nu,
affectations sensibles, JSON quoté, message inchangé, `null`/vide, `convert()` sur événement, non-fuite
de bout en bout via `PatternLayout`).
