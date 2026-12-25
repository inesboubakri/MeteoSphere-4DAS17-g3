# Guide du microservice Air & Santé

Ce guide explique ce que fait le microservice, à quoi sert chaque dossier et comment une requête voyage d'Angular jusqu'à la base de données.

- Pour la démonstration devant le professeur : [test.md](test.md)
- Pour les idées d'APIs externes : [externe-apis.md](externe-apis.md)

## Sommaire

1. [Le rôle du microservice](#1-le-rôle-du-microservice)
2. [Vue d'ensemble](#2-vue-densemble)
3. [Les données et leurs relations](#3-les-données-et-leurs-relations)
4. [Les dossiers du backend](#4-les-dossiers-du-backend)
5. [Eureka : l'annuaire](#5-eureka--lannuaire)
6. [API Gateway : la porte d'entrée](#6-api-gateway--la-porte-dentrée)
7. [Keycloak : la sécurité](#7-keycloak--la-sécurité)
8. [Angular : le lien avec le backend](#8-angular--le-lien-avec-le-backend)
9. [Un clic suivi de bout en bout](#9-un-clic-suivi-de-bout-en-bout)
10. [Communication synchrone : OpenFeign](#10-communication-synchrone--openfeign)
11. [Communication asynchrone : RabbitMQ](#11-communication-asynchrone--rabbitmq)
12. [API externe : Open-Meteo](#12-api-externe--open-meteo)
13. [Calcul de l'indice et patterns](#13-calcul-de-lindice-et-patterns)
14. [Schedulers, DTO, erreurs, Actuator](#14-schedulers-dto-erreurs-actuator)
15. [Questions possibles du professeur](#15-questions-possibles-du-professeur)

---

## 1. Le rôle du microservice

Air & Santé répond à une question : **« L'air de ma zone est-il bon pour moi ? »**

Il permet de :

- gérer les zones surveillées, les polluants, les sources de pollution et les conseils santé ;
- enregistrer des relevés de pollution et calculer leur **indice** (BON, MOYEN, MAUVAIS, TRES_MAUVAIS, DANGEREUX) ;
- donner des conseils **personnalisés** selon le profil santé (asthmatique, sportif, enfant…) ;
- prévenir quand un seuil est dépassé.

## 2. Vue d'ensemble

```text
 Navigateur : Angular (4200)
      │  1. connexion                       Keycloak (8180)
      ├───────────────────────────────────► vérifie le mot de passe, donne un TOKEN
      │
      │  2. requête HTTP + token
      ▼
 API Gateway (8080) ──── « où est AIR-ET-SANTE ? » ───► Eureka (8761)
      │
      │  3. lb://AIR-ET-SANTE (une instance au hasard)
      ▼
 Air & Santé (8086 et 8096) ───► PostgreSQL (air_et_sante_db)
      │        │         │
      │        │         └── API externe ──► Open-Meteo (Internet)
      │        └── asynchrone ──► RabbitMQ (5672)
      └── synchrone (OpenFeign) ──► Prévisions (8083) ──► PostgreSQL (prevision_db)
```

| Composant | Port | Rôle |
|---|---|---|
| Angular | 4200 | Les pages web |
| API Gateway | 8080 | Seule porte d'entrée vers les microservices |
| Air & Santé | 8086, puis 8096 | Mon microservice, en deux instances |
| Prévisions | 8083 | Le microservice de Mehdi, qui donne le vent |
| Keycloak | 8180 | Connexion, rôles, tokens |
| Eureka | 8761 | Annuaire des microservices |
| RabbitMQ | 5672, interface 15672 | Files de messages |
| PostgreSQL | 5432 | Bases de données |

## 3. Les données et leurs relations

| Entité | Contenu | Relations |
|---|---|---|
| `AirZone` | nom, position, type | a plusieurs relevés et plusieurs sources |
| `Pollutant` | symbole, unité, **seuil d'alerte** | a plusieurs relevés et plusieurs conseils |
| `AirReading` | concentration, date, source, **indice** | appartient à une zone et à un polluant |
| `PollutionSource` | usine, route, port… | appartient à une zone ; émet plusieurs polluants |
| `HealthAdvice` | message pour un niveau et un profil | appartient à un polluant |
| `SensitivityCache` | profil santé d'un utilisateur | surveille plusieurs polluants |

- **OneToMany / ManyToOne** : zone → relevés, zone → sources, polluant → relevés, polluant → conseils.
- **ManyToMany** : source ↔ polluants, profil ↔ polluants. Ce sont les actions *affecter* et *désaffecter*.
- **Cascade** : supprimer une zone supprime ses relevés et ses sources. Supprimer un polluant supprime ses relevés et ses conseils.
- **`userId`** n'est pas une clé étrangère : l'utilisateur vit dans Keycloak, pas dans ma base. Un microservice ne touche jamais à la base d'un autre.

## 4. Les dossiers du backend

### `Backend/`

| Dossier | Rôle |
|---|---|
| `air_et_sante/` | Mon microservice |
| `eureka/` | L'annuaire (correction du professeur) |
| `gateway/` | Routes, CORS, vérification du token (code des ateliers, non modifié) |
| `keycloak/` | Le royaume à importer, le script de démarrage et `update-realm.bat` (mise à jour d'un royaume déjà créé) |
| `Prevision/` | Le microservice de Mehdi, copié depuis sa branche. **Il n'est pas dans mon commit.** |

### `air_et_sante/src/main/java/tn/esprit/air_et_sante/`

| Dossier | Rôle | À retenir |
|---|---|---|
| `web/controller` | Reçoit les requêtes HTTP | Ne contient pas de logique métier |
| `web/dto` | Objets échangés en JSON | On n'expose jamais les entités |
| `web/validator` | Règle de validation en plus | Refuse une date de mesure future |
| `web/mapper` | Entité ↔ DTO | Code généré par MapStruct |
| `service` | Interfaces métier | Ce que le microservice sait faire |
| `service/impl` | Logique métier | Calculs, règles, transactions |
| `service/strategy` | Pattern **Strategy** | Trois calculs d'indice selon le profil |
| `service/factory` | Pattern **Factory** | Choisit la stratégie ou le canal de notification |
| `service/observer` | Pattern **Observer** | Prévient quand un seuil est franchi |
| `repository` | Accès à la base | Query Methods et JPQL |
| `domain`, `domain/enums` | Entités JPA et énumérations | Les tables |
| `feignClient` | Appels HTTP sortants | `PrevisionClient`, `OpenMeteoClient` |
| `producer` | Envoi vers RabbitMQ | `AirQualityProducer` |
| `consumer` | Réception depuis RabbitMQ | `MeasurementConsumer`, `ForecastConsumer` |
| `scheduler` | Tâches automatiques | Tous les jours à 1 h et à 7 h |
| `aspect` | AOP | Logs, temps d'exécution, erreurs, sans toucher aux services |
| `config` | Configuration | Sécurité, queues, Swagger, santé, Singleton |
| `exception` | Erreurs → réponses HTTP propres | 400, 404, 502, 503 |

Le trajet normal est toujours le même :

```text
Controller → Service → Repository → PostgreSQL
   (DTO)      (règles)    (entités)
```

## 5. Eureka : l'annuaire

Une adresse peut changer et un service peut avoir plusieurs instances. Personne n'écrit donc l'adresse d'un autre service en dur : on demande à Eureka.

1. **Inscription** : au démarrage, Air & Santé s'inscrit sous le nom `AIR-ET-SANTE`.
2. **Heartbeat** : il envoie « je suis vivant » toutes les 30 secondes.
3. **Expiration** : après 90 secondes sans heartbeat, Eureka peut retirer l'instance.
4. **Découverte** : le Gateway et OpenFeign gardent une copie locale de l'annuaire.

C'est pour cette copie qu'il faut attendre environ 90 secondes après le démarrage. Avant, on peut recevoir un 503.

Fichier : `application.properties`, lignes `eureka.*`.

## 6. API Gateway : la porte d'entrée

Angular ne connaît qu'une seule adresse : `http://localhost:8080/api`. C'est le **chemin** de l'URL qui dit au Gateway quel microservice appeler.

Fichier : `Backend/gateway/src/main/java/esprit/gateway/GatewayApplication.java`

```java
.route("AirEtSante", r -> r.path("/api/air-zones/**", "/api/air-readings/**", ...)
        .uri("lb://AIR-ET-SANTE"))
.route("Prevision", r -> r.path("/api/forecasts/**", "/api/cities/**", ...)
        .uri("lb://PREVISION"))
```

Pour `GET http://localhost:8080/api/air-zones`, le Gateway :

1. vérifie le **CORS** : la page vient-elle de `http://localhost:4200` ? (`CorsConfig`)
2. vérifie les **droits** (`SecurityConfig`) : lire l'air est public ; pour le reste, token absent ou faux → **401**
3. compare le **chemin** avec ses routes : `/api/air-zones` → route `AirEtSante`
4. lit `lb://AIR-ET-SANTE` : `lb` veut dire *load balancer*. Il prend les instances connues d'Eureka
5. en choisit une **au hasard** (`AirEtSanteLoadBalancerConfig`) : 8086 ou 8096
6. transmet la requête **avec le token**, puis renvoie la réponse

| Situation | Réponse |
|---|---|
| Aucun chemin ne correspond | 404 |
| La route existe, mais aucune instance n'est disponible | 503 |

## 7. Keycloak : la sécurité

Keycloak est le **seul** à voir, enregistrer et vérifier les mots de passe. Angular **redirige** vers lui, comme le décrivent les deux ateliers.

### La connexion

```text
Angular ── redirection ──► page de connexion Keycloak
Angular ◄── code ───────── Keycloak
Angular ── code ─────────► Keycloak ── token ──► Angular
```

1. `auth.service.ts` appelle `keycloak.login()` : le navigateur part sur `localhost:8180`.
2. L'utilisateur saisit son mot de passe **chez Keycloak**.
3. Keycloak renvoie vers Angular avec un **code**, échangé contre un token. C'est le *Standard flow* de l'atelier (*Authorization Code*), protégé par PKCE.
4. L'access token dure 5 minutes. Angular le renouvelle avant chaque requête si nécessaire.

### L'inscription

1. La page **Inscription** appelle `keycloak.register()` : même redirection, vers le formulaire d'inscription de Keycloak.
2. Keycloak vérifie les champs et refuse un nom ou un email déjà pris.
3. Le nouveau compte reçoit automatiquement le rôle `user` : c'est le rôle par défaut du royaume.
4. L'utilisateur revient dans Angular, déjà connecté.

**Peut-on s'inscrire comme admin ?** Non. Le formulaire n'a pas de champ rôle ; seul un administrateur le donne dans la console Keycloak.

**Quel numéro a un nouveau compte ?** `ahmed` et `amine` ont un attribut `userId` (1 et 2). Un compte créé par inscription n'en a pas : le token contient alors `compteId`, sa date de création en millisecondes. Angular (`userFromToken`) et Air & Santé (`SecurityConfig.MON_ID`) prennent `userId`, sinon `compteId`. Limite : deux comptes créés à la même milliseconde auraient le même numéro ; en production, on utiliserait l'identifiant `sub` de Keycloak.

### Ce que contient le royaume `MeteoSphere`

| Élément | Rôle |
|---|---|
| Client `gateway` | Celui de l'atelier Gateway (Client Credentials) |
| Client `air-et-sante` | Celui de l'atelier microservice. Il porte les rôles `user` et `admin` ; Postman l'utilise |
| Client `angular` | Client public pour le navigateur : il n'a pas de secret, car tout le monde pourrait le lire. *Standard flow* seulement |
| Rôle par défaut | Chaque nouveau compte reçoit `user` |
| `ahmed` | rôle `admin`, `userId` 1 |
| `amine` | rôle `user`, `userId` 2 |

Fichier : `Backend/keycloak/MeteoSphere-realm.json`. Il est importé au premier démarrage. S'il change ensuite, Keycloak garde le royaume déjà présent : il faut alors lancer **une fois** `Backend/keycloak/update-realm.bat`, Keycloak démarré. Les comptes existants sont conservés.

Les pages de connexion et d'inscription de Keycloak ont les couleurs de l'application grâce au thème `Backend/keycloak/themes/meteosphere`, copié dans Keycloak par `start-keycloak.bat`.

### Le token (JWT)

Après la connexion, Keycloak donne un token signé, valable 5 minutes. Il contient notamment :

```json
{
  "iss": "http://localhost:8180/realms/MeteoSphere",
  "preferred_username": "amine",
  "roles": ["user"],
  "userId": 2
}
```

Personne ne peut modifier `roles` ou `userId` : la signature ne serait plus valide.

### Deux contrôles

1. **Le Gateway** : le token est-il valide ? Sinon **401** (« je ne sais pas qui tu es »).
2. **Air & Santé** : le token est-il valide, et ce rôle a-t-il le droit ? Sinon **403** (« je sais qui tu es, mais c'est interdit »).

Le deuxième contrôle est utile même avec le Gateway : quelqu'un pourrait appeler directement le port 8086.

```java
@PreAuthorize("hasRole('admin')")
@PostMapping                       // créer une zone : admin seulement
```

### Qui a le droit de quoi

| Action | Visiteur | User | Admin |
|---|:---:|:---:|:---:|
| Créer un compte | oui | – | – |
| Lire zones, relevés, polluants, sources, conseils, vent | non | oui | oui |
| Voir les analyses et faire les recherches | non | oui | oui |
| Recevoir des conseils **personnalisés** | non | oui | oui |
| Créer, modifier, supprimer ces données | non | non | oui |
| Importer depuis Open-Meteo | non | non | oui |
| Gérer **son** profil santé | non | oui | oui |
| Lire le profil d'un autre | non | non | oui |
| Supprimer le profil d'un autre | non | non | oui |
| Lister tous les profils, statistiques anonymes | non | non | oui |
| Lancer les schedulers à la main | non | non | oui |

Pour « son profil », le backend compare le `userId` demandé avec celui **du token**. Changer l'identifiant dans l'URL ne sert donc à rien.

**Le visiteur** n'est pas un rôle Keycloak : c'est simplement quelqu'un **sans token**. Le `SecurityConfig` de l'atelier exige un token pour toutes les données : le Gateway lui répond **401**. Angular lui montre donc les pages publiques avec les boutons **Se connecter** et **Créer un compte**.

## 8. Angular : le lien avec le backend

Dossier : `Frontend/src/app/`

| Fichier | Rôle |
|---|---|
| `core/auth/auth.service.ts` | Connexion, inscription, déconnexion, utilisateur courant, token à jour |
| `pages/login`, `pages/register`, `pages/profile` | Boutons de redirection vers Keycloak, et profil |
| `core/auth/auth.guard.ts` | Page protégée : il faut être connecté |
| `core/auth/role.guard.ts` | Page protégée : il faut le bon rôle |
| `core/http/api.ts` | L'adresse du Gateway |
| `core/http/auth.interceptor.ts` | Ajoute `Authorization: Bearer <token>` à **chaque** requête vers le Gateway, si on est connecté |
| `core/http/error.service.ts` | Transforme une erreur du backend en message lisible |
| `shared/data/http-collection.ts` | Le CRUD : GET, POST, PUT, DELETE |
| `features/air/services/air.service.ts` | Toutes les données d'Air & Santé |
| `features/air/admin/air.tables.ts` | Description des tableaux d'administration |
| `features/air/linked-pollutants.table.ts` | Affecter / désaffecter un polluant (sources et profils) |
| `features/air/admin/admin-air-tasks/` | Lancer les schedulers |
| `features/air/user/` | Pages de l'utilisateur et du visiteur |
| `features/air/user/air-analyses/` | Rapports et recherches du backend |

### Où montrer chaque fonctionnalité du backend

| Backend | Page Angular |
|---|---|
| Moyennes par zone, top des zones | **Analyses et recherches** → Rapports |
| Relevés entre deux dates (JPQL) | **Analyses** → Relevés par période |
| Relevés par indice, **paginés par Spring** | **Analyses** → Relevés par indice |
| Zones par nom ou par type | **Analyses** → Zones |
| Sources par type ou par polluant, polluant par symbole | **Analyses** → Sources et polluants |
| Conseils par niveau et profil | **Analyses** → Conseils |
| Dernier relevé de chaque polluant | **Détails** d'une zone → Qualité actuelle |
| Créer un relevé à la main | Admin → **Zones** → **+** → Relevés → **+ Ajouter** |
| Affecter / désaffecter un polluant ou une zone à une source | Admin → **Sources** → **+** |
| Surveiller un polluant | Utilisateur → Mon profil santé → **Modifier** |
| Schedulers | Admin → **Tâches planifiées** |

- **Les guards protègent l'affichage, pas les données.** La vraie sécurité est dans le Gateway et le microservice.
- **La recherche, le tri et la pagination des tableaux** se font dans le navigateur (`data-table`). Les recherches et la pagination **du backend** sont dans la page **Analyses et recherches**.
- **Les autres modules** (Refuges, Stations, Voyages…) utilisent encore des données fictives : chaque membre branchera le sien.

## 9. Un clic suivi de bout en bout

L'admin ajoute une zone et clique sur **Enregistrer** :

1. `entity-form` vérifie les champs obligatoires.
2. `air.tables.ts` appelle `service.zones.add(...)`.
3. `HttpCollection` envoie `POST http://localhost:8080/api/air-zones`.
4. `auth.interceptor.ts` renouvelle le token si besoin et l'ajoute.
5. Le navigateur demande d'abord au Gateway s'il a le droit (requête `OPTIONS`, le *preflight* CORS).
6. Le Gateway valide le token, reconnaît `/api/air-zones` et choisit 8086 ou 8096.
7. `SecurityConfig` d'Air & Santé valide le token ; `@PreAuthorize` vérifie le rôle `admin`.
8. `@Valid` contrôle le DTO : nom vide ou latitude 200 → **400** avec un message par champ.
9. `AirZoneController` appelle `AirZoneServiceImpl.creer()`.
10. `AirZoneMapper` transforme le DTO en entité ; `IAirZoneRepository.save()` l'enregistre dans PostgreSQL.
11. La réponse **201** revient par le même chemin.
12. Angular recharge les listes : la zone apparaît.

## 10. Communication synchrone : OpenFeign

**Synchrone = j'appelle et j'attends la réponse**, comme au téléphone.

Besoin : afficher le vent prévu dans une zone. Le vent appartient à Prévisions.

```java
@FeignClient(name = "PREVISION")        // nom dans Eureka, pas d'URL ni de port
public interface PrevisionClient {
    @GetMapping("/api/forecasts")       // chemin exact chez Prévisions
    List<Forecast> findAll();
}
```

Ce qui se passe pour `GET /api/air-zones/{id}/vent` :

1. `AirZoneServiceImpl.findVent()` lit la zone dans ma base.
2. Il appelle `previsionClient.findAll()` : Feign fabrique la requête HTTP.
3. Le load balancer remplace `PREVISION` par l'adresse trouvée dans Eureka.
4. Le JSON est converti en `Forecast` et `City` : ce sont de simples **copies** du JSON, pas des entités.
5. Le service garde la ville **la plus proche** de la zone, puis la date **la plus proche** de maintenant.
6. La réponse `ZoneVentDTO` contient la zone et sa prévision.

| Problème chez Prévisions | Exception | Réponse |
|---|---|---|
| 404 | `FeignException.NotFound` | 404 |
| JSON illisible | `DecodeException` | 502 |
| Service arrêté ou absent d'Eureka | `FeignException` | 503 |

L'appel va **directement** d'Air & Santé à Prévisions, sans repasser par le Gateway. Le Gateway sert à ce qui vient de l'extérieur.

## 11. Communication asynchrone : RabbitMQ

**Asynchrone = je dépose un message et je continue**, comme une boîte aux lettres. Le destinataire peut même être arrêté : le message l'attend.

| Queue | Qui envoie | Qui reçoit |
|---|---|---|
| `airQualityQueue` | **Air & Santé** | un autre microservice (personne pour l'instant) |
| `measurementQueue` | Ingestion (pas encore branché) | **Air & Santé** |
| `forecastQueue` | Prévisions (pas encore branché) | **Air & Santé** |

**Envoi** : à chaque nouveau relevé, `AirReadingServiceImpl.creer()` enregistre en base, puis appelle `AirQualityProducer` :

```java
rabbitTemplate.convertAndSend(RabbitMQConfig.AIR_QUALITY_QUEUE, message);
```

**Réception** : la méthode est appelée toute seule à l'arrivée d'un message.

```java
@RabbitListener(queues = RabbitMQConfig.MEASUREMENT_QUEUE)
public void recevoirNotification(String message) { ... }
```

Points à connaître :

- Comme dans l'atelier, le message est un simple texte (`String`), affiché dans la console.
- Les queues sont **durables** : leur définition survit normalement au redémarrage de RabbitMQ.
- Avec deux instances, un message n'est lu que par **une seule** des deux.
- Corriger un relevé (PUT) n'envoie pas de message : seule la création le fait.
- Si RabbitMQ est arrêté, la création d'un relevé échoue, car l'envoi se fait pendant la requête.

### Synchrone ou asynchrone ?

| | Synchrone (Feign) | Asynchrone (RabbitMQ) |
|---|---|---|
| J'attends une réponse | oui | non |
| L'autre service doit être allumé | oui | non |
| Exemple | « Quel est le vent ? » | « Un nouveau relevé est arrivé » |

## 12. API externe : Open-Meteo

Même outil que pour Prévisions, avec une différence : Open-Meteo est sur Internet, pas dans Eureka. On donne donc son **URL**.

```java
@FeignClient(name = "OPEN-METEO", url = "https://air-quality-api.open-meteo.com")
```

`POST /api/air-readings/import/{zoneId}` :

1. lit la position de la zone ;
2. demande à Open-Meteo les mesures actuelles (PM10, PM2.5, CO, NO2, SO2, O3) ;
3. pour chaque polluant **présent dans ma base**, crée un relevé avec la source `API` ;
4. réutilise `creer()` : l'indice, les alertes et le message RabbitMQ sont donc automatiques.

Un clic déclenche ainsi l'API externe, la base, l'Observer **et** l'asynchrone.

## 13. Calcul de l'indice et patterns

`rapport = concentration / (seuil d'alerte × coefficient du profil)`

| Rapport | Indice |
|---|---|
| jusqu'à 0,5 | BON |
| jusqu'à 1 | MOYEN |
| jusqu'à 1,5 | MAUVAIS |
| jusqu'à 2 | TRES_MAUVAIS |
| au-delà | DANGEREUX |

| Profil | Coefficient | Pourquoi |
|---|---|---|
| Adulte sain | 1 | seuil complet |
| Sportif | 0,80 | il respire plus d'air |
| Asthmatique, enfant, personne âgée | 0,60 | plus fragiles |

**Exemple** avec un seuil de 100 et une mesure de 180 : adulte sain, 180 / 100 = 1,8 → TRES_MAUVAIS. Asthmatique, 180 / 60 = 3 → DANGEREUX. Le même air donne deux réponses : c'est l'intérêt du microservice.

| Pattern | Où | Pourquoi |
|---|---|---|
| **Strategy** | `service/strategy` | Un calcul par type de profil, sans gros `if` |
| **Factory** | `service/factory` | Donne la bonne stratégie ou le bon canal |
| **Observer** | `service/observer` | Ajouter un canal ne change pas le service |
| **Singleton** | `AirQualityGlobalConfig` | Une seule copie des coefficients |

L'Observer prévient seulement quand la situation **change** : passage au-dessus du seuil ou retour à la normale. Les emails et SMS sont pour l'instant **simulés** : ils s'affichent dans la console.

## 14. Schedulers, DTO, erreurs, Actuator

**Schedulers**

| Tâche | Heure | Rôle |
|---|---|---|
| `IndiceManquantScheduler` | 1 h 00 | Calcule l'indice des relevés qui n'en ont pas |
| `DepassementSeuilScheduler` | 7 h 00 | Liste les dépassements des dernières 24 heures |

`SchedulerTestController` permet à l'admin de les lancer à la main depuis la page **Tâches planifiées**. Il répond sur deux adresses : `/api/test/scheduler/…` (direct, 8086) et `/api/air-readings/scheduler/…`, qui utilise la route `/api/air-readings/**` déjà présente dans le Gateway. Il n'existe qu'avec le profil `dev`.

**DTO** : ils protègent la base (on choisit ce qu'on montre), évitent les boucles JSON entre entités et portent la validation (`@NotBlank`, `@NotNull`, `@DecimalMin`…).

**Erreurs** : `GlobalExceptionHandler` transforme les exceptions en réponses claires au lieu d'une erreur 500.

**Actuator** : `http://localhost:8086/api/actuator/health` donne l'état du service, de la base et le nombre de zones et de polluants. `/loggers` change le niveau des logs sans redémarrer.

## 15. Questions possibles du professeur

**Pourquoi un Gateway ?** Une seule adresse pour Angular, un seul endroit pour le CORS et le token, et l'équilibrage entre les instances.

**Différence entre Gateway et Eureka ?** Eureka est l'annuaire : il dit *où* sont les services. Le Gateway est le standard : il *transmet* les appels.

**Pourquoi ne pas lire directement la base de Prévisions ?** Chaque microservice est propriétaire de ses données. Si Mehdi change ses tables, mon service continue à marcher tant que son API ne change pas.

**Que se passe-t-il si Prévisions tombe ?** Seul le vent manque : 503 et un message. Zones, relevés et conseils continuent.

**Pourquoi vérifier le token deux fois ?** Pour que le port 8086 ne soit pas une porte ouverte à côté du Gateway.

**401 ou 403 ?** 401 : non identifié. 403 : identifié, mais sans le droit.

**Que peut faire un visiteur ?** Voir les pages publiques, se connecter ou créer un compte. Les données demandent un token, comme dans l'atelier Gateway.

**Pourquoi une redirection vers Keycloak ?** C'est le principe des deux ateliers. Angular ne voit jamais le mot de passe : il reçoit seulement un token.

**Pourquoi Postman demande-t-il un mot de passe directement ?** L'atelier y utilise *Password Credentials* avec le client `air-et-sante`. C'est pratique pour tester ; dans l'application, on utilise la redirection.

**À quoi sert Keycloak ?** Il garde les comptes, vérifie les mots de passe, donne les rôles et signe les tokens.

**L'email est-il vérifié à l'inscription ?** Non : il faudrait configurer un serveur d'envoi d'emails dans Keycloak.

**Pourquoi `@Order` dans `CorsConfig` ?** Le navigateur envoie d'abord une requête `OPTIONS` sans token. Si la sécurité passe avant le CORS, elle répond 401 et Angular est bloqué.

**Pourquoi le relevé ne contient-il pas l'indice de chaque profil ?** Il garde l'indice standard. L'indice personnel est calculé au moment de la demande, selon le profil.
