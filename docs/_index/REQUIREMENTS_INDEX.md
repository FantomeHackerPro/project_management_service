# REQUIREMENTS_INDEX — Index des exigences du Project Management Service (PMS)

> PHASE 0 — Indexation. Ce fichier recense **une ligne par exigence/règle** issue des 5 sources
> de vérité, avec : identifiant stable, source, texte condensé, priorité, lot, module cible et
> critère d'acceptation.
>
> Sources de vérité indexées :
> 1. `PRD_ASPEN_Project_Management_Service_v1_0.md` (PMS-xxx, NFR)
> 2. `PRD_ASPEN_Integration_Keycloak_Backend_v1_0.md` (KCB-xxx)
> 3. `DOCUMENTATION_architecture_spring_boot.md` (règles → **ARC-xxx**)
> 4. `Best practices developpment.md` (règles → **BP-xxx**)
> 5. `DOCUMENTATION_securite_spring_boot.md` (parties retenues → **SEC-xxx**)
>
> Règle de priorité des conflits : **PRD Keycloak Backend > PRD PMS > guides**.
> Les guides complètent les PRD ; ils ne les contredisent jamais.
>
> Légende des lots :
> - **L1** Fondations · **L2** Organisation & projets · **L3** Planification ·
>   **L4** Ressources & finances · **L5** Exécution & reporting · **L6** Durcissement
>
> Légende priorité : **Must** / **Should** (reprise du PRD ; les règles de guides sont **Must** par défaut).
>
> Package racine retenu : `fr.ece.project_management_service`. Base dédiée : `project_db`.

---

## 1. Exigences fonctionnelles — PRD PMS (§6)

### 1.1 Organisations et adhésions (module cible : `organisation`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-ORG-001 | PRD PMS §6.1 | Créer une organisation avec un Owner identifié. | Must | L2 | organisation | Organisation persistée et Owner initial associé. |
| PMS-ORG-002 | PRD PMS §6.1 | Consulter et mettre à jour une organisation. | Must | L2 | organisation | Seuls les acteurs autorisés lisent/modifient. |
| PMS-ORG-003 | PRD PMS §6.1 | Inviter un utilisateur à rejoindre une organisation. | Must | L2 | organisation | L'invitation a un état, une échéance et une trace de création. |
| PMS-ORG-004 | PRD PMS §6.1 | Accepter ou refuser une invitation. | Must | L2 | organisation | Adhésion créée seulement après acceptation valide. |
| PMS-ORG-005 | PRD PMS §6.1 | Gérer les adhésions et leur statut. | Must | L2 | organisation | Ajout/suspension/retrait soumis à autorisation et traçabilité. |
| PMS-ORG-006 | PRD PMS §6.1 | Owner attribue des permissions spécifiques aux Admins. | Must | L2 | organisation | Aucun droit non attribué n'est accordé implicitement. |
| PMS-ORG-007 | PRD PMS §6.1 | Préserver l'accès automatique de l'Owner aux projets qu'il a créés. | Must | L2 | organisation | La délégation de gestion ne supprime pas cet accès. |
| PMS-ORG-008 | PRD PMS §6.1 | Gérer l'ajout de membres d'organisation à un projet. | Must | L2 | organisation | Accès projet limité au périmètre organisation/projet. |

### 1.2 Gestion des projets (module cible : `projet`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-PRJ-001 | PRD PMS §6.2 | Créer un projet au sein d'une organisation. | Must | L2 | projet | Projet lié à une organisation et à un créateur. |
| PMS-PRJ-002 | PRD PMS §6.2 | Lister/consulter les projets accessibles à l'utilisateur. | Must | L2 | projet | Aucun projet hors périmètre n'est exposé. |
| PMS-PRJ-003 | PRD PMS §6.2 | Modifier les métadonnées d'un projet. | Must | L2 | projet | Champs modifiables et droits contrôlés. |
| PMS-PRJ-004 | PRD PMS §6.2 | Archiver et restaurer un projet selon permissions. | Must | L2 | projet | État conservé ; opérations tracées. |
| PMS-PRJ-005 | PRD PMS §6.2 | Supprimer un projet selon règles de gouvernance. | Must | L2 | projet | Suppression protégée contre actions non autorisées/accidentelles. |
| PMS-PRJ-006 | PRD PMS §6.2 | Gérer les membres et rôles propres au projet. | Must | L2 | projet | Adhésions projet distinctes des adhésions organisation. |
| PMS-PRJ-007 | PRD PMS §6.2 | Protéger l'accès de l'Owner créateur malgré une délégation. | Must | L2 | projet | Accès Owner conservé conformément à la règle validée. |

### 1.3 WBS, activités et jalons (module cible : `wbs`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-WBS-001 | PRD PMS §6.3 | Créer/déplacer/réordonner/supprimer des éléments WBS. | Must | L3 | wbs | Hiérarchie cohérente ; contraintes respectées. |
| PMS-WBS-002 | PRD PMS §6.3 | Gérer activités et sous-activités. | Must | L3 | wbs | Une activité peut avoir parent et enfants selon règles. |
| PMS-WBS-003 | PRD PMS §6.3 | Gérer les jalons. | Must | L3 | wbs | Jalon identifiable comme élément de durée nulle (ou modèle retenu). |
| PMS-WBS-004 | PRD PMS §6.3 | Empêcher les cycles hiérarchiques. | Must | L3 | wbs | Une activité ne peut devenir son propre ancêtre. |
| PMS-WBS-005 | PRD PMS §6.3 | Conserver l'ordre et la structure de la WBS. | Must | L3 | wbs | Les consultations restituent la structure attendue. |

### 1.4 Planification et dépendances (module cible : `planification`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-PLAN-001 | PRD PMS §6.4 | Gérer dates, durées et calendriers des activités. | Must | L3 | planification | Valeurs validées selon calendriers et règles. |
| PMS-PLAN-002 | PRD PMS §6.4 | Gérer les dépendances FS, SS, FF, SF. | Must | L3 | planification | Type et décalage persistés et restitués. |
| PMS-PLAN-003 | PRD PMS §6.4 | Détecter et bloquer les dépendances circulaires. | Must | L3 | planification | Toute mutation créant un cycle est rejetée. |
| PMS-PLAN-004 | PRD PMS §6.4 | Prendre en charge 3 catégories de calendriers. | Must | L3 | planification | Calendriers projet/équipe/ressource représentables. |
| PMS-PLAN-005 | PRD PMS §6.4 | Gérer les exceptions de calendrier. | Must | L3 | planification | Exceptions définies et prises en compte dans les calculs. |
| PMS-PLAN-006 | PRD PMS §6.4 | Gérer les contraintes de dates. | Must | L3 | planification | Contraintes explicites et validées. |
| PMS-PLAN-007 | PRD PMS §6.4 | Recalculer les dates selon règles automatiques. | Must | L3 | planification | Impacts sur activités dépendantes cohérents. |
| PMS-PLAN-008 | PRD PMS §6.4 | Ajustement manuel des dates avec analyse des impacts. | Must | L3 | planification | Conséquences visibles avant validation (utilisateur autorisé). |
| PMS-PLAN-009 | PRD PMS §6.4 | Gérer le chemin critique dynamique. | Must | L3 | planification | Résultat recalculable après changement réseau/durées. |
| PMS-PLAN-010 | PRD PMS §6.4 | Gérer plusieurs baselines approuvées. | Must | L3 | planification | Baselines conservées et identifiables. |

### 1.5 Ressources et affectations (module cible : `ressource`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-RES-001 | PRD PMS §6.5 | Créer et gérer les ressources de projet. | Must | L4 | ressource | Ressources rattachées au périmètre approprié. |
| PMS-RES-002 | PRD PMS §6.5 | Affecter une/plusieurs ressources à une activité. | Must | L4 | ressource | Affectations et unités de charge persistées. |
| PMS-RES-003 | PRD PMS §6.5 | Gérer disponibilité et calendrier des ressources. | Must | L4 | ressource | Disponibilité prise en compte dans les contrôles de charge. |
| PMS-RES-004 | PRD PMS §6.5 | Détecter surcharges et conflits d'affectation. | Must | L4 | ressource | Périodes et ressources concernées identifiées. |
| PMS-RES-005 | PRD PMS §6.5 | Proposer des pistes de résolution des conflits. | Should | L4 | ressource | Suggestions explicables ; aucune modification sans validation. |
| PMS-RES-006 | PRD PMS §6.5 | Autoriser une exception de surcharge selon permission. | Must | L4 | ressource | Exception explicitement confirmée et auditée. |

### 1.6 Finances et budgets (module cible : `finance`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-FIN-001 | PRD PMS §6.6 | Associer plusieurs budgets/enveloppes à un projet. | Must | L4 | finance | Chaque budget identifié, typé et rattaché au projet. |
| PMS-FIN-002 | PRD PMS §6.6 | Enregistrer montants planifiés et réalisés. | Must | L4 | finance | Montants historisés ou traçables. |
| PMS-FIN-003 | PRD PMS §6.6 | Suivre les coûts des activités et ressources. | Must | L4 | finance | Coûts agrégrables au niveau projet. |
| PMS-FIN-004 | PRD PMS §6.6 | Comparer budget prévu et consommation réelle. | Must | L4 | finance | Écarts calculés selon une règle validée. |
| PMS-FIN-005 | PRD PMS §6.6 | Gérer devise, précision et règles d'arrondi. | Must | L4 | finance | Règles monétaires cohérentes et documentées. |

### 1.7 Exécution et avancement (module cible : `execution`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-EXEC-001 | PRD PMS §6.7 | Mettre à jour statut et avancement d'une activité. | Must | L5 | execution | Transitions d'état contrôlées. |
| PMS-EXEC-002 | PRD PMS §6.7 | Enregistrer dates réelles et infos d'exécution. | Must | L5 | execution | Données réelles distinctes des données planifiées. |
| PMS-EXEC-003 | PRD PMS §6.7 | Calculer l'avancement des tâches parentes (règle hybride). | Must | L5 | execution | Règle combine les éléments définis par la politique métier. |
| PMS-EXEC-004 | PRD PMS §6.7 | Conserver l'historique des mises à jour d'avancement. | Must | L5 | execution | Modifications significatives retraçables. |
| PMS-EXEC-005 | PRD PMS §6.7 | Gérer les écarts planification/exécution. | Must | L5 | execution | Écarts de dates/durée/coûts consultables. |

### 1.8 Reporting et vues (module cible : `reporting`)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-REP-001 | PRD PMS §6.8 | Fournir des indicateurs de synthèse par projet. | Must | L5 | reporting | Indicateurs respectent le périmètre d'accès. |
| PMS-REP-002 | PRD PMS §6.8 | Fournir des vues de planification et de suivi. | Must | L5 | reporting | Données exposées sous forme exploitable frontend. |
| PMS-REP-003 | PRD PMS §6.8 | Filtrer les données par critères métier. | Must | L5 | reporting | Filtres ne contournent pas les autorisations. |
| PMS-REP-004 | PRD PMS §6.8 | Exporter données et rapports dans les formats retenus. | Must | L5 | reporting | Formats et périmètres d'export validés. |
| PMS-REP-005 | PRD PMS §6.8 | Conserver la traçabilité des rapports partagés. | Should | L5 | reporting | Accès et révocations traçables si partage externe activé. |

---

## 2. Exigences non fonctionnelles — PRD PMS (§12)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| PMS-NFR-001 | PRD PMS §12 | Isolation des données par organisation et projet. | Must | Transverse (L2+) | configs + tous | Tests négatifs inter-organisation/projet systématiques. |
| PMS-NFR-002 | PRD PMS §12 | API versionnées et documentées OpenAPI. | Must | L1 | configs | Contrats consultables et cohérents. |
| PMS-NFR-003 | PRD PMS §12 | Gestion uniforme des erreurs. | Must | L1 | configs | Format d'erreur commun + correlationId. |
| PMS-NFR-004 | PRD PMS §12 | Logs structurés et métriques de santé. | Must | L1 | configs | Actuator + instrumentation opérationnelle. |
| PMS-NFR-005 | PRD PMS §12 | Cohérence transactionnelle locale. | Must | L1+ | services/providers | Transactions PostgreSQL pour invariants PMS. |
| PMS-NFR-006 | PRD PMS §12 | Pas de transactions distribuées inter-microservices. | Must | L2+ | integration | Appels interservices avec gestion d'échec explicite. |
| PMS-NFR-007 | PRD PMS §12 | Service testable automatiquement. | Must | L1+ | transverse | Tests unitaires, intégration, couverture mesurée. |
| PMS-NFR-008 | PRD PMS §12 | Configuration distincte par environnement. | Must | L1 | configs | Profils local, test, production. |
| PMS-NFR-009 | PRD PMS §12 | Évolution indépendante du service. | Must | L1+ | configs | Aucun couplage direct aux schémas DB d'autres services. |

---

## 3. Exigences d'intégration Keycloak — PRD Keycloak (§8)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| KCB-001 | PRD KC §8 | Les 3 microservices valident localement les access tokens Keycloak. | Must | L1 | configs/security | Validation locale effective par le PMS. |
| KCB-002 | PRD KC §8 | Chaque API vérifie la signature avec les clés publiques JWKS. | Must | L1 | configs/security | Signature vérifiée via JWKS. |
| KCB-003 | PRD KC §8 | Chaque API vérifie issuer, audience et expiration. | Must | L1 | configs/security | Les 3 champs contrôlés ; rejet sinon. |
| KCB-004 | PRD KC §8 | Mapping commun et documenté des claims d'identité. | Must | L1 | configs/security | Mapping du subject/claims documenté et appliqué. |
| KCB-005 | PRD KC §8 | Identity utilise un client technique dédié (Admin REST). | Must | — (Identity) | — | **Hors PMS** — noté pour traçabilité inter-services. |
| KCB-006 | PRD KC §8 | Authentification du client technique via Client Credentials. | Must | L2 | integration | Client Credentials utilisé pour les appels sortants PMS. |
| KCB-007 | PRD KC §8 | Privilèges Admin REST = moindre privilège. | Must | — (Identity) | — | **Hors PMS** — noté pour traçabilité. |
| KCB-008 | PRD KC §8 | Opérations d'administration auditées et idempotentes. | Must | — (Identity) | — | **Hors PMS** — noté pour traçabilité. |
| KCB-009 | PRD KC §8 | Identity bloque les comptes ASPEN non actifs. | Must | L2 | integration + configs | Statut ASPEN vérifié avant opérations protégées (contrat à valider). |
| KCB-010 | PRD KC §8 | Aucun microservice n'accède directement à PostgreSQL Keycloak. | Must | L1 | configs | Aucune datasource Keycloak dans le PMS. |
| KCB-011 | PRD KC §8 | Les tokens Google ne sont pas acceptés comme access tokens ASPEN. | Must | L1 | configs/security | Token Google rejeté (401). |
| KCB-012 | PRD KC §8 | Erreurs JWT/JWKS traitées de manière sûre ; token non vérifiable rejeté. | Must | L1 | configs/security | Jeton non vérifiable → 401, sans fuite d'information. |
| KCB-013 | PRD KC §8 | Aucun secret ou token complet dans les logs. | Must | L1 | configs | Logs sans token/secret complet. |
| KCB-014 | PRD KC §8 | Échec en fail closed si la décision Security est indisponible/non fiable. | Must | L2 | integration | Timeout/réponse invalide → refus. |

---

## 4. Règles d'architecture — guide Architecture (ARC-xxx)

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| ARC-001 | Archi §1 | Organisation du code **par module fonctionnel** (package `nom_module`), pas par couche. | Must | L1 | tous | Un module = un package autonome. |
| ARC-002 | Archi §3.1 | Packages communs `configs` (sécurité, web, OpenAPI, beans, persistance) et `enums` (énums partagées). | Must | L1 | configs, enums | Aucune logique métier dans `configs`. |
| ARC-003 | Archi §3.2 | Une énumération partagée par ≥2 modules est déplacée dans `enums`. | Must | L1+ | enums | Énum partagée hors des `entities` de module. |
| ARC-004 | Archi §4 | Structure interne d'un module : `entities`, `repository`, `dtos/request`, `dtos/response`, `controllers/api`, `mapper`, `services`, `services/providers`. | Must | L1+ | tous | Arborescence conforme par module. |
| ARC-005 | Archi §4.1 | Les entités `@Entity` décrivent uniquement la persistance ; jamais exposées aux clients. | Must | L1+ | tous | DTO systématiques ; aucune entité en sortie. |
| ARC-006 | Archi §4.2 | Les interfaces `Repository` ne sont appelées que par les services du module. | Must | L1+ | tous | Pas d'accès repository depuis contrôleur/autre module. |
| ARC-007 | Archi §4.3 | DTO séparés en `request` (validation) et `response` (champs utiles seulement). | Must | L1+ | tous | Deux sous-packages distincts ; réponse sans champ interne. |
| ARC-008 | Archi §4.4 | Contrôleurs fins : reçoivent, valident, appellent le service, retournent un DTO. Aucune logique métier. | Must | L1+ | tous | Contrôleurs sans repository ni logique métier. |
| ARC-009 | Archi §4.5 | Mapper en **interface** (implémentation générée, ex. MapStruct) ; centralise les conversions. | Must | L1+ | tous | Pas de copie champ par champ dans services/contrôleurs. |
| ARC-010 | Archi §4.6 | Séparation **interface service + provider** (`<Entité>Service` / `<Entité>ServiceProvider` `@Service`). | Must | L1+ | tous | Contrôleurs dépendant de l'interface uniquement. |
| ARC-011 | Archi §4.6 | `@Transactional` placé sur les méthodes du **provider**, jamais sur les contrôleurs. | Must | L1+ | tous | Transactions au niveau service. |
| ARC-012 | Archi §6 | Règle de dépendance : `controller → service → repository`, jamais l'inverse. | Must | L1+ | tous | Aucune dépendance remontante/circulaire. |
| ARC-013 | Archi §6 | Communication inter-modules via **interface service** de l'autre module, jamais son repository. | Must | L1+ | tous | Aucun import de repository inter-module. |
| ARC-014 | Archi §7 | Conventions de nommage : `<Entité>Repository`, `<Entité>CreateRequest`, `<Entité>Response`, `<Entité>Mapper`, `<Entité>Service`, `<Entité>ServiceProvider`, `<Entité>RestController`. | Must | L1+ | tous | Noms conformes et cohérents. |
| ARC-015 | Archi §10 | Gestion d'erreurs centralisée (`@RestControllerAdvice`) placée dans `configs`. | Must | L1 | configs | Advice global unique, hors modules métier. |
| ARC-016 | Archi §10 | Pas de dépendances circulaires entre modules ; revoir le découpage si nécessaire. | Must | L1+ | tous | Graphe de modules acyclique. |
| ARC-017 | Archi §9 | Checklist « nouveau module » suivie pour chaque module. | Must | L1+ | tous | Structure + config sécurité + enums conformes. |

---

## 5. Règles de sécurité — guide Sécurité (parties retenues) et PRD (SEC-xxx)

> Le guide Sécurité décrit un service **émetteur** de JWT (jjwt, HS256, login, refresh, BCrypt).
> Le PMS **ne fait rien de cela** : Resource Server Keycloak. N'ont été conservées que les règles
> compatibles (voir §14 du PROMPT).

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| SEC-001 | Sécu §7.4 / KC §5 | `SecurityConfig` : chaîne **stateless** (`STATELESS`). | Must | L1 | configs/security | Aucune session HTTP créée. |
| SEC-002 | Sécu §7.4 | CSRF désactivé (API sans session/cookie d'auth). | Must | L1 | configs/security | Protection CSRF désactivée explicitement. |
| SEC-003 | Sécu §7.4 | Routes publiques listées explicitement ; **tout le reste protégé** par défaut. | Must | L1 | configs/security | `anyRequest().authenticated()` ; pas de `permitAll()` sur `/**`. |
| SEC-004 | Sécu §7.4 | Configuration CORS restreinte aux origines connues (jamais `*` avec identifiants). | Must | L1 | configs/security | CORS explicite et restrictif. |
| SEC-005 | Sécu §7.4 | `@EnableMethodSecurity` + `@PreAuthorize` pour autoriser par méthode. | Must | L1+L2 | configs/security | Méthodes sensibles protégées. |
| SEC-006 | Sécu §9 | `RestAuthenticationEntryPoint` → **401 JSON** (pas de jeton / invalide / expiré). | Must | L1 | configs/security | Réponse 401 JSON cohérente. |
| SEC-007 | Sécu §9 | `RestAccessDeniedHandler` → **403 JSON** (authentifié mais rôle/permission insuffisant). | Must | L1 | configs/security | Réponse 403 JSON cohérente. |
| SEC-008 | Sécu §12 | Tests 401/403 : route protégée sans jeton → 401 ; valide → 200 ; rôle insuffisant → 403. | Must | L1+ | configs/security | Tests MockMvc présents et verts. |
| SEC-009 | Sécu §7.4/§14 | Ne jamais désactiver la sécurité « temporairement » ; ne pas exposer de page par défaut. | Must | L1 | configs/security | Aucun `permitAll()` global. |
| SEC-010 | Sécu §11 | Refuser l'algorithme `none` ; imposer l'algorithme attendu. | Must | L1 | configs/security | Algorithme de signature imposé, `none` refusé. |
| SEC-011 | Sécu §11 / KC §5 | Vérifier systématiquement signature, expiration, émetteur (et audience). | Must | L1 | configs/security | Trois/quatre contrôles actifs par requête. |
| SEC-012 | Sécu §11 | HTTPS/TLS en production ; jeton intercepté = jeton volé. | Must | L6 | configs | TLS exigé hors local. |
| SEC-013 | Sécu §11 | Aucune donnée sensible dans le payload JWT (payload lisible). | Must | L1 | configs/security | Pas de donnée sensible exploitée depuis le jeton. |
| SEC-014 | Sécu §2/§11 | Ne jamais journaliser jetons/secrets ; journaliser connexions/échecs/révocations sans jeton. | Must | L1 | configs | Logs sans jeton/secret. |
| SEC-015 | Sécu §11 | CORS restreint ; en-têtes de sécurité (HSTS, X-Content-Type-Options) en prod. | Should | L6 | configs | En-têtes présents en prod. |
| SEC-016 | PRD PMS §11 | Anti-IDOR : l'accès par identifiant ne suffit jamais à autoriser. | Must | L2+ | tous | Contrôle systématique propriété/périmètre. |
| SEC-017 | PRD PMS §11 | Cloisonnement strict par organisation et projet. | Must | L2+ | tous | Isolation vérifiée par tests négatifs. |
| SEC-018 | PRD PMS §8.2 / KC §5 | JWT valide ≠ autorisation métier ; décision Security ALLOW/DENY requise. | Must | L2 | integration | Décision contextuelle avant opération protégée. |
| SEC-019 | PRD PMS §4.2 / KC-014 | Fail closed : décision indisponible/invalide/incertaine → refus. | Must | L2 | integration | Timeout/réponse invalide → refus sûr. |
| SEC-020 | PRD PMS §8.2 | Appels interservices : identité de service dédiée + Client Credentials, scopes/audiences minimaux. | Must | L2 | integration | Client Credentials à privilèges minimaux. |
| SEC-021 | PRD PMS §11 | Rôles/scopes techniques Keycloak ≠ permissions métier ASPEN. | Must | L2 | configs/security + integration | Pas de confusion technique/métier. |
| SEC-022 | PRD PMS §8.1 / KC §5 | Aucun stockage de mot de passe, aucun login, aucun refresh token émis par le PMS. | Must | L1 | configs/security | PMS sans auth propre. |
| SEC-023 | PRD PMS §11 | Vérification du statut du compte ASPEN selon le contrat Identity (à valider). | Must | L2 | integration | Compte non actif → opérations protégées refusées. |

---

## 6. Bonnes pratiques — guide Bonnes pratiques (BP-xxx)

### 6.1 Architecture / code / qualité

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-001 | BP §1 | Séparation des responsabilités : contrôleur→service→repository ; services sans HTTP. | Must | L1+ | tous | Aucune logique métier dans les contrôleurs. |
| BP-002 | BP §1 | Programmer contre des interfaces (interface de service + implémentation). | Must | L1+ | tous | Dépendance à l'interface, pas au provider. |
| BP-003 | BP §1 | Ne jamais exposer les entités ; DTO + mapper dédié. | Must | L1+ | tous | Aucune entité JPA en sortie d'API. |
| BP-004 | BP §6 | Injection de dépendances **par constructeur** ; immuabilité quand possible (records DTO). | Must | L1+ | tous | Constructor injection ; DTO en `record`. |
| BP-005 | BP §6 | SOLID/DRY/KISS ; pas de sur-ingénierie ; `Optional` en retour. | Must | L1+ | tous | Code lisible, gestion explicite des `null`. |
| BP-006 | BP §6 | Pas de logique métier dans entités anémiques ni contrôleurs (la logique vit dans le service/domaine). | Must | L1+ | tous | Règles métier dans providers/domaine. |
| BP-007 | BP §6 / §11 | Analyse statique et **formatage automatique (Spotless)** intégrés au pipeline. | Must | L1 | configs (build) | `spotless:check` vert. |
| BP-008 | BP §12 | Documentation d'architecture (structure des modules, décisions/ADR). | Must | L1+ | docs | Décisions documentées dans `docs/_index`. |
| BP-009 | BP §12 | Commentaires qui expliquent le **pourquoi**, pas le quoi. | Should | L1+ | tous | Commentaires utiles uniquement. |

### 6.2 API REST

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-010 | BP §2 / PRD §10 | Ressources **au pluriel**, noms (pas de verbes) ; préfixe `/api/v1`. | Must | L1+ | tous | Chemins conformes. |
| BP-011 | BP §2 | Verbes HTTP corrects (GET/POST/PUT/PATCH/DELETE). | Must | L1+ | tous | Sémantique HTTP respectée. |
| BP-012 | BP §2 | Codes de statut cohérents : 200/201/204/400/401/403/404/409/422/500. | Must | L1+ | tous | Codes conformes par cas. |
| BP-013 | BP §2 | Pagination, tri, filtrage sur **toutes** les collections (jamais de liste non bornée). | Must | L1+ | tous | Toute collection paginée/triable/filtrable. |
| BP-014 | BP §2 / PRD §10 | Format d'erreur uniforme : code, message, détails, horodatage, correlationId. | Must | L1 | configs | Schéma d'erreur unique. |
| BP-015 | BP §2 | Idempotence : PUT/DELETE rejouables ; clé d'idempotence pour POST sensibles. | Must | L2+ | tous | Opérations sensibles idempotentes. |
| BP-016 | BP §2 | Documenter l'API avec OpenAPI/Swagger généré du code et tenu à jour. | Must | L1 | configs | OpenAPI exposé et cohérent. |

### 6.3 Validation / erreurs

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-017 | BP §3 / PRD §10 | Validation de toutes les entrées en bordure (Bean Validation `@NotNull/@Size/@Email…`) + `@Valid`. | Must | L1+ | tous | DTO request validés ; `@Valid` sur contrôleurs. |
| BP-018 | BP §3 | Gestion centralisée des exceptions (`@RestControllerAdvice`) dans `configs`. | Must | L1 | configs | Advice global unique. |
| BP-019 | BP §3 | Exceptions métier **explicites** (ex. ressource introuvable, conflit métier). | Must | L1+ | common | Exceptions dédiées au domaine. |
| BP-020 | BP §3 | Ne jamais exposer détails internes (stack trace, SQL, noms de classes) dans les erreurs. | Must | L1 | configs | Aucun détail technique fuité. |
| BP-021 | BP §3 | Échouer vite : vérifier les préconditions en début de méthode. | Must | L1+ | tous | Validations précoces. |

### 6.4 Persistance

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-022 | BP §5 / PRD §13 | Migrations **Flyway** versionnées ; jamais de modification manuelle du schéma. | Must | L1+ | configs (db) | Migrations versionnées et reproductibles. |
| BP-023 | BP §5 | Transactions au niveau service, courtes, bien délimitées. | Must | L1+ | services/providers | `@Transactional` sur providers. |
| BP-024 | BP §5 | Éviter le N+1 (`JOIN FETCH`, entity graphs, projections) ; surveiller les requêtes. | Must | L2+ | tous | Pas de N+1 sur lectures de collections. |
| BP-025 | BP §5 | Index sur colonnes de filtre/jointure/tri ; vérifier avec `EXPLAIN`. | Must | L2+ | configs (db) | Index présents sur colonnes critiques. |
| BP-026 | BP §5 | Contraintes d'intégrité en base (FK, unicité, non nul) en plus de la validation applicative. | Must | L1+ | configs (db) | Contraintes déclarées en migration. |
| BP-027 | BP §5 | Suppression logique (soft delete) et audit (qui/quand) quand l'historique est nécessaire. | Must | L1+ | tous | Colonnes d'audit + soft delete. |
| BP-028 | BP §5 | Verrouillage optimiste `@Version` pour la concurrence. | Must | L2+ | tous | Colonne `version` sur entités mutables. |

### 6.5 Tests

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-029 | BP §7 | Pyramide de tests (beaucoup d'unitaires, intégration raisonnable, peu d'E2E). | Must | L1+ | transverse | Répartition conforme. |
| BP-030 | BP §7 / PRD §14 | Unitaires JUnit 5 + Mockito isolant la logique métier. | Must | L1+ | tous | Tests providers présents. |
| BP-031 | BP §7 | Intégration avec **Testcontainers PostgreSQL** (base réelle, pas en mémoire). | Must | L1+ | transverse | Tests IT avec conteneur PostgreSQL. |
| BP-032 | BP §7 | Tests de contrat d'API (MockMvc) verrouillant le comportement exposé. | Must | L1+ | tous | Tests MockMvc par endpoint. |
| BP-033 | BP §7 | Tests indépendants et déterministes (pas d'ordre, d'horloge, de réseau). | Must | L1+ | transverse | Tests reproductibles. |
| BP-034 | BP §7 / PRD §14 | Un test reproduit chaque bug corrigé (non-régression). | Must | L1+ | transverse | Test ajouté à chaque correctif. |
| BP-035 | BP §7 / PRD §14 | Couverture JaCoCo comme **indicateur**, pas comme objectif. | Should | L1+ | transverse | Rapport JaCoCo généré et suivi. |

### 6.6 Observabilité / performance / configuration / CI

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| BP-036 | BP §9 / PRD §15 | Logs **structurés JSON** avec niveaux et **correlationId** propagé. | Must | L1 | configs | Logs structurés + correlationId. |
| BP-037 | BP §9 / PRD §11 | Ne jamais journaliser de données sensibles (mots de passe, jetons, données perso). | Must | L1 | configs | Filtrage des données sensibles. |
| BP-038 | BP §9 / PRD §15 | Métriques (latence, débit, erreurs, saturation) via Actuator + Micrometer. | Must | L1 | configs | Actuator/Micrometer opérationnels. |
| BP-039 | BP §9 / PRD §15 | Health checks **liveness/readiness** exposés. | Must | L1 | configs | Sondes activées. |
| BP-040 | BP §8 / PRD §17 | Timeouts, retries avec backoff et circuit breakers (Resilience4j) sur appels externes Security/Identity. | Must | L2 | integration | Résilience configurée sur appels sortants. |
| BP-041 | BP §10 | Externaliser la configuration (12-facteurs) ; profils par environnement. | Must | L1 | configs | Config externalisée ; profils local/test/prod. |
| BP-042 | BP §10 | Valeurs par défaut sûres + **validation au démarrage** (échec rapide si variable manquante). | Must | L1 | configs | Démarrage échoue si config obligatoire absente. |
| BP-043 | BP §10 / PRD §4.2 | Aucun secret en dur ; secrets via variables d'environnement. | Must | L1 | configs | Aucun secret dans Git. |
| BP-044 | BP §11 / PRD §19 | CI reproductible : compilation, tests, analyse statique, scan de sécurité à chaque commit. | Should | L6 | configs (CI) | Pipeline CI fonctionnel. |
| BP-045 | BP §11 | Commits atomiques (Conventional Commits), branches courtes, PR relues. | Should | L1+ | transverse | Historique conforme. |
| BP-046 | BP §8 | Services **stateless** pour l'échelle horizontale ; état en base/cache/jeton. | Must | L1+ | tous | Aucun état serveur en mémoire non partagé. |
| BP-047 | BP §4 | CORS restreint, TLS partout, en-têtes de sécurité (OWASP Top 10). | Must | L1/L6 | configs | Mesures OWASP appliquées. |
| BP-048 | BP §4 | Aucune cryptographie maison ; standards éprouvés (Keycloak/OIDC). | Must | L1 | configs/security | Pas de crypto propriétaire. |

---

## 7. Contraintes non négociables (PROMPT §CONTRAINTES) — rappel traçable

| ID | Source | Texte condensé | Prio | Lot | Module | Critère d'acceptation |
|---|---|---|---|---|---|---|
| CON-001 | PROMPT | Le PMS ne gère ni authentification, mot de passe, refresh token, émission JWT, ni admin Keycloak ; n'accède jamais à une base d'un autre service. | Must | L1+ | configs/security | Aucune de ces responsabilités dans le code. |
| CON-002 | PROMPT | Aucune entité JPA retournée par un contrôleur ; DTO request/response distincts. | Must | L1+ | tous | Vérifié par revue + tests. |
| CON-003 | PROMPT | Owner : accès automatique aux projets créés malgré délégation ; Admin : uniquement permissions attribuées ; opérations Owner-only non délégables ; adhésions organisation/projet distinctes. | Must | L2 | organisation + projet | Règles appliquées et testées. |
| CON-004 | PROMPT | Cycles WBS/dépendances interdits ; dépendances FS/SS/FF/SF ; plusieurs baselines ; surcharge détectée, suggestions non appliquées sans validation, exception soumise à permission et auditée ; planifié vs réel distingués ; budgets multiples avec arrondis documentés. | Must | L3+L4 | wbs/planification/ressource/finance | Invariants testés. |
| CON-005 | PROMPT | Opérations sensibles auditées : création/suppression projet, changement d'adhésion, délégation, modification structurante planification, dépassement budgétaire validé. | Must | L2+ | audit | Journal d'audit alimenté. |
| CON-006 | PROMPT | **Aucune logique du moteur de simulation** (horloge simulée, Runs, scénarios, événements aléatoires, classement). | Must | L1+ | tous | Aucune occurrence dans le code. |
| CON-007 | PROMPT | Pas de secret en dur ; TLS hors local ; issuer/JWKS/audience distincts par environnement. | Must | L1/L2 | configs | Config par environnement. |
| CON-008 | PROMPT | Contrats Security/Identity non finalisés → interface + stub/mock documenté ; ne jamais inventer un contrat validé. | Must | L2 | integration | Stubs documentés + OPEN_QUESTIONS. |

---

## 8. Synthèse quantitative

| Famille | Nombre d'entrées |
|---|---|
| PMS-ORG | 8 |
| PMS-PRJ | 7 |
| PMS-WBS | 5 |
| PMS-PLAN | 10 |
| PMS-RES | 6 |
| PMS-FIN | 5 |
| PMS-EXEC | 5 |
| PMS-REP | 5 |
| PMS-NFR | 9 |
| KCB | 14 |
| ARC | 17 |
| SEC | 23 |
| BP | 48 |
| CON | 8 |
| **Total** | **170** |

> Les identifiants PMS-xxx et KCB-xxx proviennent des PRD. Les identifiants ARC-xxx, SEC-xxx, BP-xxx
> et CON-xxx sont **créés** lors de l'indexation pour rendre les guides et contraintes vérifiables et traçables.
