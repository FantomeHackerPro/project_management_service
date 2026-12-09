ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

## **ASPEN** 

# **PRODUCT REQUIREMENTS DOCUMENT** 

### **Project Management Service** 

**Version 1.0 — Document de cadrage fonctionnel et technique** 

Statut : version initiale — base de validation Date : 7 décembre 2026 

ASPEN — Project Management Service | Version 1.0 | 1 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

### **Fiche de contrôle du document** 

|**Élément**|**Valeur**|
|---|---|
|Produit|ASPEN — plateforme web de gestion et de simulation de<br>projets|
|Composant|Project Management Service(microservice métier)|
|Statut|Version initiale — base de validation|
|Périmètre|Gestion métier des organisations, projets, planification,<br>ressources,finances,exécution et reporting|
|Responsable de réalisation backend|Un développeur backend —périmètre ASPEN backend|
|Architecture|Microservices Spring Boot, Java JDK 25, Maven,<br>PostgreSQL,REST/JSON|



ASPEN — Project Management Service | Version 1.0 | 2 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

### **Historique et gouvernance du document** 

|**Version**|**Date**|**Description**|
|---|---|---|
|||Création du PRD Project<br>Management Service à partir des|
|1.0|07/12/2026|décisions ASPEN déjà établies. Les<br>contrats d’API et certaines règles<br>détaillées restent à valider.|



Ce document décrit les besoins et exigences du microservice. Il ne constitue pas encore une spécification technique exhaustive des API, ni un plan d’implémentation. Les exemples de ressources, permissions et endpoints sont indicatifs tant qu’ils ne sont pas explicitement validés. 

### **1. Résumé exécutif** 

Le Project Management Service (PMS) est le microservice métier responsable des données et opérations de gestion de projet dans ASPEN. Il porte le cycle de vie des organisations et des projets, la structuration du travail, la planification, les ressources, les budgets, le suivi d’exécution et les rapports. Il fournit des API REST/JSON consommées principalement par le frontend React d’ASPEN et collabore avec les microservices Identity et Security. 

Le service ne réalise pas le moteur de simulation. Le moteur de simulation est hors du périmètre de responsabilité attribué au développeur backend du présent lot. Le PMS doit néanmoins structurer et exposer les données métier nécessaires à une intégration ultérieure avec ce moteur, sans implémenter ses mécanismes de simulation. 

### **2. Contexte produit et objectifs** 

ASPEN est une application web de gestion et de simulation de projets destinée notamment à l’apprentissage de la gestion de projet. Le produit s’inspire des fonctions de gestion de projet de ProjectLibre Desktop, avec une expérience interactive enrichie à terme par la simulation. 

#### **2.1 Objectifs du service** 

- Centraliser la gestion des organisations, des projets et de leurs données métier. 

- Permettre la création, la consultation, la modification et l’archivage contrôlé des projets. 

- Gérer les activités, jalons, dépendances, calendriers, contraintes et références de planification. 

- Gérer les ressources, leurs affectations, disponibilités et conflits de charge. 

- Gérer les informations financières et les budgets à plusieurs niveaux. 

- Suivre l’exécution réelle et les mises à jour d’avancement. 

- Produire des vues, indicateurs et rapports de gestion. 

- Appliquer les décisions d’autorisation rendues par Security Service et préserver l’isolation des données. 

#### **2.2 Indicateurs de réussite proposés** 

|**Indicateur**|**Cible/ principe**|
|---|---|
|Intégrité métier|Aucune mutation ne doit contourner les règles métier ou<br>les contrôles d’accès.|
|Isolation|Aucune lecture ou mutation inter-organisation/projet sans<br>autorisation explicite.|
|Traçabilité|Les opérations métier sensibles et les changements<br>structurants sont auditables.|
|Qualité|Tests unitaires et d’intégration couvrant les règles métier<br>et les frontières interservices.|
|Disponibilité|Objectif global ASPEN indicatif déjà évoqué : 99,5 %, à<br>confirmerpour le PMS et son infrastructure.|



ASPEN — Project Management Service | Version 1.0 | 3 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

### **3. Périmètre fonctionnel** 

#### **3.1 Inclus** 

- Organisations : création, consultation, mise à jour et cycle de vie. 

- Invitations et adhésions des membres aux organisations et aux projets, selon les règles de gouvernance. 

- Projets : création, chargement/consultation, mise à jour, archivage et suppression contrôlée. 

- WBS et activités : structure hiérarchique flexible, tâches, sous-tâches et jalons. 

- Planification : dates, durées, calendriers, contraintes, dépendances et chemin critique. 

- Ressources : ressources de projet, affectations, disponibilité, charge et détection de conflits. 

- Finances : budgets multiples et suivi des coûts selon les règles détaillées à préciser. 

- Exécution : avancement, dates réelles, statut et historique des mises à jour. 

- Reporting : tableaux de bord, indicateurs et exports relevant du périmètre métier. 

- Intégration avec Identity Service et Security Service. 

#### **3.2 Exclus** 

- Authentification, gestion des mots de passe, sessions et fédération Google : Keycloak. 

- Gestion du profil d’identité et du cycle de vie du compte ASPEN : Identity Service. 

- Définition et décision centralisées des autorisations : Security Service. 

- Moteur de simulation, horloge simulée, exécution accélérée, événements aléatoires, scénarios de simulation et classement multicritère des Runs. 

- Interface utilisateur React et personnalisation des écrans Keycloak. 

- Édition collaborative temps réel et synchronisation distribuée avancée, sauf décision ultérieure. 

### **4. Architecture et principes de conception** 

#### **4.1 Architecture cible** 

Le PMS est un microservice Spring Boot autonome, doté de sa propre base PostgreSQL `project_db`. Il communique avec les autres services par REST/JSON pour le MVP. Il ne partage aucune base de données et n’effectue aucune jointure interservices. 

|**Composant**|**Responsabilité**|**Interaction avec PMS**|
|---|---|---|
|Frontend React / Aurora|Interface ASPEN|Appelle les API PMS avec un JWT<br>Keycloak.|
|Keycloak|Authentification et émission des JWT|Le PMS valide localement les JWT<br>via issuer/JWKS.|
|Identity Service|Identité et cycle de vie des comptes|Échanges REST/JSON pour les<br>informations d’identité nécessaires.|
|Security Service|Décisions ALLOW/DENY et<br>politiques d’accès|Le PMS demande une décision<br>d’autorisation contextualisée.|
|Project Management Service|Données et opérations métier projet|Propriétaire des organisations,<br>adhésions, projets et données de<br>gestion.|
|PostgreSQL project_db|Persistance PMS|Base dédiée, sans accès direct des<br>autres services.|



#### **4.2 Principes obligatoires** 

- Chaque microservice possède sa base de données et demeure seul propriétaire de ses données. 

- Les échanges interservices du MVP utilisent REST/JSON ; aucun broker de messages n’est requis au démarrage. 

- Le PMS valide localement la signature, l’émetteur, l’audience et l’expiration de chaque JWT. 

- La validation du JWT ne suffit pas : le PMS vérifie aussi l’autorisation métier via Security Service. 

ASPEN — Project Management Service | Version 1.0 | 4 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

- Le service applique le principe du refus par défaut. Si la décision d’autorisation centrale est indisponible ou non fiable, l’opération protégée échoue de manière sûre (fail closed). 

- Les contrôles locaux minimaux restent présents dans le PMS : validation des entrées, contrôle des états, propriété des ressources et protection des endpoints. 

- Aucune logique métier ne doit dépendre d’un accès direct aux tables d’un autre microservice. 

#### **4.3 Architecture logicielle interne** 

Le service adopte une architecture modulaire en couches, sans imposer une architecture hexagonale : présentation/API, application/services métier, domaine/modèle métier, persistance/repositories et intégrations externes. Les modules doivent rester faiblement couplés et exposer des contrats internes explicites. 

- API : contrôleurs REST, DTO de requête/réponse, validation et gestion uniforme des erreurs. 

- Application : orchestration des cas d’utilisation et transactions métier. 

- Domaine : entités, règles, objets de valeur et invariants. 

- Infrastructure : repositories PostgreSQL, clients REST Identity/Security, configuration et observabilité. 

- Tests : tests unitaires, tests d’intégration avec PostgreSQL via Testcontainers et tests de contrats interservices. 

### **5. Acteurs et gouvernance** 

|**Acteur**|**Droits/ rôle métier**|
|---|---|
|Owner de l’organisation|Conserve automatiquement l’accès aux projets qu’il a<br>créés, même si la gestion est déléguée à un Project<br>Manager. Certaines décisions de gouvernance restent<br>réservées à l’Owner.|
|Admin d’organisation|Dispose uniquement des permissions explicitement<br>attribuéespar l’Owner;aucunprivilègeglobal implicite.|
|Project Manager|Gère les projets dans le périmètre de délégation qui lui<br>est accordé.|
|Membre d’organisation|Accède aux projets et fonctions selon ses adhésions et<br>permissions.|
|Membre de projet|Accède aux seules données et opérations autorisées sur<br>leprojet concerné.|
|Utilisateur ASPEN|Identité authentifiée par Keycloak et compte ASPEN géré<br>par IdentityService.|



Décision de gouvernance déjà retenue : le modèle d’administration suit l’option C, dans laquelle l’Owner attribue des permissions spécifiques aux Admins ; certaines opérations de gouvernance restent Owner-only. Le catalogue exact des permissions et les règles de priorité entre rôles et délégations doivent être finalisés dans la matrice Security. 

### **6. Exigences fonctionnelles** 

#### **6.1 Organisations et adhésions** 

Le PMS est propriétaire des organisations, invitations et adhésions. Le parcours de référence est : créer une organisation, inviter les membres de l’organisation, créer/charger/supprimer des projets selon les droits, puis ajouter des membres de l’organisation aux projets. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-ORG-001|Créer une organisation<br>avec un Owner identifié.|Must|L’organisation est persistée<br>et son Owner initial est<br>associé.|
|PMS-ORG-002|Consulter et mettre à jour<br>les informations d’une|Must|Seuls les acteurs autorisés<br>peuvent lire ou modifier|
||organisation.||l’organisation.|



ASPEN — Project Management Service | Version 1.0 | 5 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-ORG-003|Inviter un utilisateur à<br>rejoindre une organisation.|Must|Une invitation possède un<br>état, une échéance et une<br>trace de création.|
|PMS-ORG-004|Accepter ou refuser une<br>invitation.|Must|L’adhésion n’est créée<br>qu’après acceptation<br>valide.|
|PMS-ORG-005|Gérer les adhésions et leur<br>statut.|Must|Ajout, suspension ou retrait<br>soumis à autorisation et<br>traçabilité.|
|PMS-ORG-006|Permettre à l’Owner<br>d’attribuer des permissions<br>spécifiques aux Admins.|Must|Aucun droit non attribué<br>n’est implicitement<br>accordé.|
|PMS-ORG-007|Préserver l’accès<br>automatique de l’Owner<br>auxprojetsqu’il a créés.|Must|La délégation de gestion<br>ne supprime pas cet accès.|
|PMS-ORG-008|Gérer l’ajout de membres<br>d’organisation à un projet.|Must|L’accès projet est limité au<br>périmètre<br>organisation/projet.|



#### **6.2 Gestion des projets** 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-PRJ-001|Créer un projet au sein<br>d’une organisation.|Must|Le projet est lié à une<br>organisation et à un<br>créateur.|
|PMS-PRJ-002|Lister et consulter les<br>projets accessibles à<br>l’utilisateur.|Must|Aucun projet hors<br>périmètre autorisé n’est<br>exposé.|
|PMS-PRJ-003|Modifier les métadonnées<br>d’unprojet.|Must|Les champs modifiables et<br>droits sont contrôlés.|
|PMS-PRJ-004|Archiver et restaurer un<br>projet selon les<br>permissions.|Must|L’état du projet est<br>conservé et les opérations<br>sont tracées.|
|PMS-PRJ-005|Supprimer un projet selon<br>les règles de gouvernance.|Must|La suppression est<br>protégée contre les actions<br>non autorisées et<br>accidentelles.|
|PMS-PRJ-006|Gérer les membres et rôles<br>propres au projet.|Must|Les adhésions projet sont<br>distinctes des adhésions<br>organisation.|
|PMS-PRJ-007|Protéger l’accès de l’Owner<br>créateur malgré une<br>délégation degestion.|Must|L’accès Owner est<br>conservé conformément à<br>la règle validée.|



#### **6.3 Structure du travail : WBS, activités et jalons** 

Les décisions de conception retenues prévoient une WBS flexible, des jalons possibles à plusieurs niveaux selon les règles de modélisation, et la prise en charge des sous-tâches. Le modèle doit permettre une structure hiérarchique sans imposer un nombre fixe de niveaux. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-WBS-001|Créer, déplacer,<br>réordonner et supprimer<br>des éléments WBS.|Must|La hiérarchie reste<br>cohérente et les opérations<br>respectent les contraintes.|
|PMS-WBS-002|Gérer les activités et sous-<br>activités.|Must|Une activité peut avoir un<br>parent et des enfants selon<br>les règles métier.|



ASPEN — Project Management Service | Version 1.0 | 6 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-WBS-003|Gérer les jalons.|Must|Un jalon est identifiable<br>comme élément de durée<br>nulle ou selon le modèle<br>retenu.|
|PMS-WBS-004|Empêcher les cycles<br>hiérarchiques.|Must|Une activité ne peut<br>devenir sonpropre ancêtre.|
|PMS-WBS-005|Conserver l’ordre et la<br>structure de la WBS.|Must|Les consultations restituent<br>la structure attendue.|



#### **6.4 Planification et dépendances** 

La planification retenue est hybride : calcul automatique des dates et ajustements manuels possibles, avec évaluation des impacts. Le modèle doit supporter les quatre relations FS, SS, FF et SF. Les dépendances circulaires sont bloquées. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-PLAN-001|Gérer dates, durées et<br>calendriers des activités.|Must|Les valeurs sont validées<br>selon les calendriers et<br>règles métier.|
|PMS-PLAN-002|Gérer les dépendances FS,<br>SS, FF et SF.|Must|Le type et le décalage<br>éventuel sont persistés et<br>restitués.|
|PMS-PLAN-003|Détecter et bloquer les<br>dépendances circulaires.|Must|Toute mutation qui crée un<br>cycle est rejetée.|
|PMS-PLAN-004|Prendre en charge trois<br>catégories de calendriers.|Must|Calendriers projet, équipe<br>et ressource sont<br>représentables.|
|PMS-PLAN-005|Gérer les exceptions de<br>calendrier.|Must|Les exceptions peuvent<br>être définies et prises en<br>compte dans les calculs.|
|PMS-PLAN-006|Gérer les contraintes de<br>dates.|Must|Les contraintes sont<br>explicites et validées.|
|PMS-PLAN-007|Recalculer les dates selon<br>les règles automatiques.|Must|Les impacts sur les<br>activités dépendantes sont<br>cohérents.|
|PMS-PLAN-008|Permettre l’ajustement<br>manuel des dates avec<br>analyse des impacts.|Must|L’utilisateur autorisé voit les<br>conséquences avant<br>validation si nécessaire.|
|PMS-PLAN-009|Gérer le chemin critique<br>dynamique.|Must|Le résultat peut être<br>recalculé après<br>changement du réseau ou<br>des durées.|
|PMS-PLAN-010|Gérer plusieurs références<br>de planification approuvées<br>(baselines).|Must|Les baselines approuvées<br>sont conservées et<br>identifiables.|



#### **6.5 Ressources et affectations** 

Les ressources sont gérées dans le périmètre projet avec prise en compte des disponibilités, calendriers et affectations. La règle retenue pour les conflits est : détecter les surcharges, proposer des solutions et permettre une confirmation d’exception selon les permissions. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-RES-001|Créer et gérer les<br>ressources de projet.|Must|Les ressources sont<br>rattachées au périmètre<br>approprié.|
|PMS-RES-002|Affecter une ou plusieurs<br>ressources à une activité.|Must|Les affectations et unités<br>de charge sontpersistées.|



ASPEN — Project Management Service | Version 1.0 | 7 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-RES-003|Gérer disponibilité et<br>calendrier des ressources.|Must|La disponibilité est prise en<br>compte dans les contrôles<br>de charge.|
|PMS-RES-004|Détecter les surcharges et<br>conflits d’affectation.|Must|Le système identifie les<br>périodes et ressources<br>concernées.|
|PMS-RES-005|Proposer des pistes de<br>résolution des conflits.|Should|Les suggestions sont<br>explicables et ne modifient<br>rien sans validation.|
|PMS-RES-006|Autoriser une exception de<br>surcharge selon<br>permission.|Must|L’exception est<br>explicitement confirmée et<br>auditée.|



#### **6.6 Finances et budgets** 

La décision validée prévoit une gestion des budgets multiples. Les catégories exactes, règles de calcul, devise(s), taxes et granularité comptable ne sont pas encore spécifiées et doivent faire l’objet d’une validation métier. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-FIN-001|Associer plusieurs budgets<br>ou enveloppes financières<br>à unprojet.|Must|Chaque budget est<br>identifié, typé et rattaché à<br>unprojet.|
|PMS-FIN-002|Enregistrer les montants<br>planifiés et réalisés selon<br>les catégories retenues.|Must|Les montants sont<br>historisés ou traçables.|
|PMS-FIN-003|Suivre les coûts associés<br>aux activités et ressources.|Must|Les coûts peuvent être<br>agrégés au niveauprojet.|
|PMS-FIN-004|Comparer budget prévu et<br>consommation réelle.|Must|Les écarts sont calculés<br>selon une règle validée.|
|PMS-FIN-005|Gérer devise, précision et<br>règles d’arrondi.|Must|Les règles monétaires sont<br>cohérentes et<br>documentées.|



#### **6.7 Exécution et avancement** 

Le PMS gère le suivi d’exécution réel du projet, sans faire tourner la simulation. Les décisions déjà retenues couvrent le suivi d’exécution et plusieurs modes de calcul de progression. La progression d’une tâche parente est hybride. 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-EXEC-001|Mettre à jour le statut et<br>l’avancement d’une<br>activité.|Must|Les transitions d’état sont<br>contrôlées.|
|PMS-EXEC-002|Enregistrer dates réelles et<br>informations d’exécution.|Must|Les données réelles sont<br>distinguées des données<br>planifiées.|
|PMS-EXEC-003|Calculer l’avancement des<br>tâches parentes selon une<br>règle hybride.|Must|La règle combine les<br>éléments définis par la<br>politique métier.|
|PMS-EXEC-004|Conserver l’historique des<br>mises à jour d’avancement.|Must|Les modifications<br>significatives sont<br>retraçables.|
|PMS-EXEC-005|Gérer les écarts entre<br>planification et exécution.|Must|Les écarts de dates, durée<br>et coûts sont consultables.|



#### **6.8 Reporting et vues** 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-REP-001|Fournir des indicateurs de<br>synthèseparprojet.|Must|Les indicateurs respectent<br>lepérimètre d’accès.|



ASPEN — Project Management Service | Version 1.0 | 8 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-REP-002|Fournir des vues de<br>planification et de suivi.|Must|Les données sont<br>exposées sous forme<br>exploitablepar le frontend.|
|PMS-REP-003|Filtrer les données par<br>critères métier.|Must|Les filtres ne permettent<br>pas de contourner les<br>autorisations.|
|PMS-REP-004|Exporter les données et<br>rapports dans les formats<br>retenus.|Must|Les formats et périmètres<br>d’export sont validés.|
|PMS-REP-005|Conserver la traçabilité des<br>rapports partagés.|Should|Les accès et révocations<br>sont traçables si partage<br>externe activé.|



### **7. Règles métier transversales** 

- Un projet appartient à une organisation ; l’appartenance et les permissions sont contrôlées à chaque opération. 

- Les adhésions organisation et projet sont deux notions distinctes. 

- L’Owner de l’organisation conserve automatiquement l’accès aux projets qu’il a créés, même en cas de délégation. 

- Les Admins ne disposent que des permissions attribuées explicitement par l’Owner. 

- Les opérations Owner-only ne peuvent pas être réalisées par simple délégation à un Admin ou Project Manager. 

- Les dépendances circulaires et les cycles WBS sont interdits. 

- Les modifications de planification doivent préserver la cohérence des dépendances et calendriers. 

- Une surcharge de ressource est détectée ; son acceptation éventuelle dépend d’une permission et doit être tracée. 

- Les données de simulation, snapshots et Runs ne sont pas gérés par ce service dans le périmètre actuel. 

### **8. Intégration avec Identity et Security** 

#### **8.1 Authentification et identité** 

- Keycloak réalise l’authentification via OIDC Authorization Code + PKCE pour le frontend React. 

- Le PMS reçoit un JWT Keycloak en Bearer et valide localement signature, issuer, audience et expiration via JWKS. 

- Le PMS ne stocke pas de mot de passe et ne réalise pas de login. 

- Identity Service est la source de référence des informations de profil et de l’état du compte ASPEN. 

- Les contrats précis permettant de vérifier l’état actif d’un compte et de résoudre l’identité applicative doivent être alignés avec le PRD Identity. 

#### **8.2 Autorisation** 

- Le PMS demande à Security Service une décision ALLOW/DENY pour les opérations protégées. 

- La demande doit inclure l’identité de l’acteur, l’action, la ressource, le contexte organisation/projet et les attributs nécessaires. 

- Le PMS reste responsable de fournir un contexte métier exact et de vérifier les invariants locaux. 

- Une décision DENY bloque l’opération. Une indisponibilité, réponse invalide ou erreur non fiable entraîne un refus sécurisé. 

- Les échanges interservices utilisent une identité de service dédiée et Client Credentials, avec scopes/audiences minimaux. 

Les noms d’endpoints, schémas JSON, audiences, scopes, mécanismes de cache et délais de timeout doivent être définis dans une spécification de contrats interservices commune. 

ASPEN — Project Management Service | Version 1.0 | 9 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

### **9. Modèle de données conceptuel** 

Le modèle logique ci-dessous constitue un point de départ. Il ne remplace pas le modèle relationnel détaillé ni les décisions de normalisation. 

|**Agrégat/ entité**|**Responsabilité/ principales données**|
|---|---|
|Organization|Identifiant, nom, description, statut, Owner, dates de<br>création et modification.|
|OrganizationInvitation|Organisation, destinataire, initiateur, statut, jeton<br>d’invitation sécurisé ou référence,expiration.|
|OrganizationMembership|Organisation, identité ASPEN, statut d’adhésion, dates et<br>métadonnées.|
|Project|Organisation, créateur, nom, description, statut, dates,<br>paramètres et métadonnées.|
|ProjectMembership|Projet, identité ASPEN, rôle métier éventuel, statut et<br>dates.|
|WorkItem / Activity|Projet, parent WBS, type, nom, description, durée, dates,<br>statut,ordre.|
|Milestone|Référence de l’élément WBS,date et attributs dejalon.|
|Dependency|Activité source, activité cible, type FS/SS/FF/SF,<br>décalage.|
|Calendar|Périmètre projet/équipe/ressource, règles de travail,<br>fuseau etpériodes.|
|CalendarException|Calendrier, période,type et règle d’exception.|
|Constraint|Élémentplanifié,type de contrainte,date etparamètres.|
|Baseline|Projet, version approuvée, date de référence, auteur et<br>données figées.|
|Resource|Projet,type,capacité,disponibilité,coût et calendrier.|
|ResourceAssignment|Ressource,activité,unités, période et coût.|
|Budget|Projet,type d’enveloppe,devise,montant etpériode.|
|CostRecord|Projet/activité/ressource, catégorie, montant, date et<br>source.|
|ExecutionUpdate|Activité, progression, statut, dates réelles, auteur et<br>horodatage.|
|Audit / ChangeRecord|Acteur, action, ressource, horodatage, corrélation et<br>résumé des changements.|



Les références vers les utilisateurs sont des identifiants externes stables issus de l’écosystème ASPEN ; aucune clé 

étrangère SQL ne doit pointer vers la base Identity. Les références interservices sont gérées par identifiants et contrats API. 

### **10. API — principes et familles fonctionnelles** 

Les API sont REST/JSON, versionnées et documentées via OpenAPI. Les routes ci-dessous sont des exemples de structuration et ne sont pas des contrats finaux validés. 

|**Famille**|**Exemples indicatifs**|
|---|---|
|Organisations|/api/v1/organizations|
|Invitations et adhésions|/api/v1/organizations/{organizationId}/invitations ;<br>/members|
|Projets|/api/v1/projects|
|Membresprojet|/api/v1/projects/{projectId}/members|
|WBS et activités|/api/v1/projects/{projectId}/work-items|
|Dépendances|/api/v1/projects/{projectId}/dependencies|
|Calendriers|/api/v1/projects/{projectId}/calendars|
|Ressources|/api/v1/projects/{projectId}/resources|
|Budgets et coûts|/api/v1/projects/{projectId}/budgets; /costs|



ASPEN — Project Management Service | Version 1.0 | 10 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**Famille**|**Exemples indicatifs**|
|---|---|
|Exécution|/api/v1/projects/{projectId}/execution-updates|
|Reporting|/api/v1/projects/{projectId}/reports|



- Utiliser des DTO distincts des entités persistées. 

- Valider les entrées et limiter les tailles de payload. 

- Appliquer pagination, tri et filtres de manière cohérente. 

- Retourner des erreurs structurées avec code métier, message exploitable et correlationId. 

- Prévoir une stratégie d’idempotence pour les opérations sensibles ou répétables. 

- Ne jamais exposer les champs internes ou données d’autres organisations. 

### **11. Sécurité, confidentialité et audit** 

- JWT validé localement sur chaque requête protégée. 

- Autorisations centralisées via Security Service, avec refus par défaut. 

- Cloisonnement strict par organisation et projet. 

- Protection contre l’IDOR : l’accès à une ressource par son identifiant ne suffit jamais à autoriser sa lecture ou sa mutation. 

- Validation côté serveur de toutes les règles métier, même si le frontend applique des contrôles UX. 

- Aucune donnée secrète, token, code OIDC ou mot de passe dans les logs. 

- Journalisation des opérations sensibles : création/suppression de projet, changement d’adhésion, délégation, modification structurante de planification, dépassement budgétaire validé. 

- Minimisation des données personnelles et politique de conservation à définir. 

- Protection des appels interservices par TLS hors environnement local, identifiants de service dédiés et rotation des secrets. 

### **12. Exigences non fonctionnelles** 

|**ID**|**Exigence**|**Priorité**|**Critère d’acceptation**|
|---|---|---|---|
|PMS-NFR-001|Respecter l’isolation des<br>données par organisation<br>etprojet.|Must|Tests négatifs inter-<br>organisation/projet<br>systématiques.|
|PMS-NFR-002|Fournir des API<br>versionnées et<br>documentées OpenAPI.|Must|Contrats consultables et<br>cohérents.|
|PMS-NFR-003|Assurer une gestion<br>uniforme des erreurs.|Must|Format d’erreur commun et<br>correlationId.|
|PMS-NFR-004|Fournir logs structurés et<br>métriques de santé.|Must|Actuator et instrumentation<br>opérationnelle.|
|PMS-NFR-005|Garantir la cohérence<br>transactionnelle locale.|Must|Transactions PostgreSQL<br>pour les invariants PMS.|
|PMS-NFR-006|Ne pas dépendre de<br>transactions distribuées<br>entre microservices.<br>|Must|Appels interservices<br>conçus avec gestion<br>d’échec explicite.|
|PMS-NFR-007|Être testable<br>automatiquement.|Must|Tests unitaires, intégration<br>et couverture mesurée.|
|PMS-NFR-008|Supporter une<br>configuration distincte par<br>environnement.|Must|Profils local, test et<br>production.|
|PMS-NFR-009|Permettre l’évolution<br>indépendante du service.|Must|Aucun couplage direct aux<br>schémas DB des autres<br>services.|



ASPEN — Project Management Service | Version 1.0 | 11 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

### **13. Stack technique et outils** 

|**Élément**|**Choix retenu**|
|---|---|
|Langage|Java — JDK 25|
|Framework|SpringBoot|
|Build|Maven|
|Base de données|PostgreSQL — base dédiéeproject_db|
|Communication|REST/JSONpour le MVP|
|Sécurité|Spring Security Resource Server / validation JWT, client<br>interservices à définir|
|Validation|Jakarta Bean Validation|
|Mapping|MapStruct|
|Productivité|Lombok,SpringBoot DevTools|
|Documentation API|OpenAPI|
|Migrations|Flyway|
|Tests d’intégration|Testcontainers|
|Couverture|JaCoCo|
|Formatage|Spotless|
|Observabilité|SpringBoot Actuator et logs structurés|
|IDE|IntelliJ IDEA sous Windows|
|Conteneurisation|Docker Desktop pour l’environnement local|



### **14. Stratégie de tests et critères de qualité** 

- Tests unitaires des services métier et règles de validation. 

- Tests de repositories et migrations sur PostgreSQL réel via Testcontainers. 

- Tests d’intégration des contrôleurs REST, sécurité JWT et gestion d’erreurs. 

- Tests de contrat pour les clients Identity et Security. 

- Tests d’autorisation : utilisateur sans accès, membre d’une autre organisation, rôle insuffisant, délégation expirée ou révoquée. 

- Tests de cohérence : cycles WBS/dépendances, calendriers, recalcul des dates, conflits de ressources, budgets et avancement. 

- Tests de non-régression à chaque correction de bug. 

- Analyse de couverture JaCoCo ; seuil cible à fixer avec l’équipe, sans considérer le pourcentage seul comme preuve de qualité. 

### **15. Observabilité et exploitation** 

- Health checks de l’application et de la connexion PostgreSQL. 

- Métriques sur latence API, taux d’erreur, saturation, pool de connexions et appels interservices. 

- Logs structurés avec correlationId/traceId. 

- Ne pas journaliser les tokens ou données personnelles non nécessaires. 

- Surveiller les échecs et délais des appels à Security et Identity. 

- Définir sauvegarde, restauration, migration et stratégie de reprise de project_db avant production. 

### **16. Découpage fonctionnel et priorisation** 

Le développement doit suivre une approche progressive : fondations MVP d’abord, puis couverture métier étendue. Les exigences marquées Must restent nécessaires à la complétude du périmètre produit ; cette priorisation indique l’ordre de réalisation, pas une suppression des fonctionnalités. 

ASPEN — Project Management Service | Version 1.0 | 12 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**Lot**|**Contenu**|**Résultat attendu**|
|---|---|---|
|Lot 1 — Fondations|Structure Spring Boot, configuration,<br>PostgreSQL, migrations, JWT,<br>erreurs,logs,OpenAPI,tests.|Service démarrable, sécurisé et<br>observable.|
|Lot 2 — Organisation et projets|Organisations, invitations, adhésions,<br>projets, membres, permissions via<br>Security.|Cycle de vie de base opérationnel.|
|Lot 3 — Planification|WBS, activités, jalons, dépendances,<br>calendriers, contraintes, dates et<br>baselines.|Modèle de planification cohérent.|
|Lot 4 — Ressources et finances|Ressources, affectations, charge,<br>conflits,budgets et coûts.|Gestion des capacités et des coûts.|
|Lot 5 — Exécution et reporting|Avancement, dates réelles,<br>historiques, indicateurs, vues et<br>exports.|Suivi de projet exploitable.|
|Lot 6 — Durcissement|Sécurité approfondie, tests complets,<br>performance, documentation,<br>exploitation.|Version prête pour intégration et<br>validation.|



### **17. Dépendances et risques** 

|**Dépendance/ risque**|**Impact**|**Mesure/ décision attendue**|
|---|---|---|
|Contrat Security Service non finalisé|Impossible de stabiliser les contrôles<br>d’autorisation.|Définir ensemble le contrat de<br>décision et la matrice depermissions.|
|Contrat Identity Service non finalisé|Résolution identité/statut compte<br>incertaine.|Définir les identifiants stables et la<br>vérification d’état.|
|Règles métier de planification<br>incomplètes|Résultats incohérents sur dates et<br>dépendances.|Spécifier les algorithmes et cas<br>limites avant implémentation.|
|Budgets multiples insuffisamment<br>détaillés|Modèle financier incomplet.|Valider catégories, devises, coûts et<br>règles d’écart.|
|Frontière simulation/PMS|Risque de duplication des<br>responsabilités.|Maintenir le moteur de simulation<br>hors du PMS ; définir seulement les<br>contrats de données futurs.|
|Dépendance synchrone Security|Disponibilité du PMS affectée en cas<br>d’indisponibilité Security.|Timeouts, métriques, refus sécurisé<br>et stratégie de résilience.|



### **18. Décisions déjà établies et points à valider** 

#### **18.1 Décisions déjà établies** 

- Trois microservices backend indépendants : Security, Identity et Project Management. 

- PMS propriétaire des organisations, projets, adhésions, planification, ressources, finances, exécution et reporting. 

- Architecture microservices avec Spring Boot, Java 25, Maven et PostgreSQL. 

- Une base dédiée par microservice ; REST/JSON uniquement pour le MVP. 

- Keycloak gère l’authentification ; tous les services valident localement les JWT. 

- Security Service centralise les décisions d’autorisation ; PMS conserve les contrôles métier locaux. 

- Owner conserve automatiquement l’accès aux projets qu’il a créés malgré une délégation. 

- Owner attribue des permissions spécifiques aux Admins ; certaines opérations sont Owner-only. 

- WBS flexible ; sous-tâches ; jalons ; dépendances FS/SS/FF/SF ; cycles bloqués. 

- Planification hybride ; calendriers projet/équipe/ressource ; exceptions ; chemin critique dynamique ; plusieurs baselines approuvées. 

- Conflits de ressources détectés, solutions proposées, exception soumise aux permissions. 

- Progression des tâches parentes hybride ; budgets multiples. 

- Le moteur de simulation est hors du périmètre d’implémentation PMS. 

ASPEN — Project Management Service | Version 1.0 | 13 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

#### **18.2 Points restant à valider** 

- Matrice exhaustive des permissions et liste exacte des opérations Owner-only. 

- Contrats REST/JSON Identity ↔ PMS et Security ↔ PMS, audiences, scopes et identité technique. 

- Règles exactes d’invitation, expiration, réinvitation et transfert d’Owner. 

- Politique de suppression : suppression logique, archivage, restauration et purge définitive. 

- Détail des statuts organisation/projet/activité et transitions autorisées. 

- Algorithmes exacts de calcul des dates, contraintes, calendriers, chemin critique et propagation. 

- Règles de calcul de charge, unités, capacité et coûts des ressources. 

- Modèle de budgets multiples, devises, catégories et règles d’arrondi. 

- Définition précise des méthodes de calcul de progression et des indicateurs. 

- Formats d’import/export et périmètre de partage externe des rapports. 

- Stratégie de concurrence, verrouillage optimiste et gestion des mises à jour simultanées. 

- Politique de rétention des historiques et journaux métier. 

- Seuils de performance, volumétrie cible et objectifs de disponibilité spécifiques au PMS. 

### **19. Livrables attendus** 

- Code source du microservice dans le dépôt privé `aspen-project-management-service`. 

- Documentation d’architecture et de configuration. 

- Modèle de données et migrations Flyway. 

- Spécification OpenAPI des endpoints. 

- Clients et contrats d’intégration Identity/Security. 

- Tests unitaires, intégration et non-régression. 

- Rapport de couverture et résultats de qualité. 

- Documentation de démarrage local, variables d’environnement et exploitation. 

- Jeu de données de démonstration non sensible, si nécessaire. 

### **20. Définition de terminé (Definition of Done)** 

- Les exigences du lot concerné sont implémentées et reliées à des critères d’acceptation. 

- Les règles métier sont validées côté serveur. 

- Les contrôles JWT et autorisations sont testés. 

- L’isolation entre organisations et projets est vérifiée par des tests négatifs. 

- Les migrations sont reproductibles sur une base PostgreSQL vierge. 

- Les API sont documentées et les erreurs structurées. 

- Les tests unitaires et d’intégration passent. 

- Les logs et métriques nécessaires sont présents sans fuite de secrets. 

- Les décisions et limites connues sont documentées. 

- Aucune logique du moteur de simulation n’a été introduite dans le PMS sans décision explicite de changement de périmètre. 

### **Annexe A — Glossaire** 

|**Terme**|**Définition**|
|---|---|
|ASPEN|Plateforme web degestion et de simulation deprojets.|
|PMS|Project Management Service, microservice métier de<br>gestion deprojet.|
|WBS|Work Breakdown Structure, décomposition hiérarchique<br>du travail.|
|Baseline|Référence approuvée d’unplan à une date donnée.|



ASPEN — Project Management Service | Version 1.0 | 14 

ASPEN  |  PRODUCT REQUIREMENTS DOCUMENT 

|**Terme**|**Définition**|
|---|---|
|Owner|Propriétaire de l’organisation, avec droits de gouvernance<br>réservés.|
|Project Manager|Acteur chargé de gérer un projet dans un périmètre<br>délégué.|
|JWT|Jeton signé utilisé pour transporter les claims d’identité et<br>d’accès.|
|Fail closed|En cas d’incertitude ou d’échec du contrôle, l’accès est<br>refusé.|



### **Annexe B — Avertissement de validation** 

Ce PRD est une version initiale structurée à partir des décisions de conception ASPEN déjà communiquées. Les exigences métier marquées Must expriment le périmètre cible ; les règles encore non détaillées sont explicitement signalées comme points à valider. Avant le développement de chaque lot, les contrats d’API, les règles de calcul et les critères d’acceptation détaillés devront être confirmés. 

ASPEN — Project Management Service | Version 1.0 | 15 

