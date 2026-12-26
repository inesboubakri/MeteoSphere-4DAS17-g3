# Microservice Planificateur de Voyages (`planificateur-voyages`)

Microservice Spring Boot **4.2.0** / Spring Cloud **2026.0.0** / Java **21** / **Neo4j** pour la plateforme **MeteoSphere** (aligné sur les branches `Prevision` et `Air_et_sante`).

## Ports & Configuration

- **Port par défaut :** `8087` (context-path `/api`)
- **2e instance (load balancing) :** profil `instance2` → port `8097`
- **Eureka Server :** `http://localhost:8761/eureka` (`spring.application.name=planificateur-voyages`)
- **API Gateway unique :** `http://localhost:8080` (route `lb://planificateur-voyages`, Swagger unifié : `http://localhost:8080/swagger-ui.html`)
- **Keycloak (realm partagé `MeteoSphere`) :** `http://localhost:8180/realms/MeteoSphere`
- **Neo4j :** `bolt://localhost:7687` (`neo4j` / `${NEO4J_PASSWORD:neo4j123}`) — script d'initialisation dans [seed.cypher](seed.cypher) (`trip-tunisie-1` appartient à `userId = "2"`, soit `amine` dans le realm `MeteoSphere`)
- **RabbitMQ :** `localhost:5672` (`guest` / `guest`) — exchange topic `meteosphere.events`
- **Actuator :** `/api/actuator/health`, `/api/actuator/info`, `/api/actuator/metrics`
- **Swagger UI :** `http://localhost:8087/api/swagger-ui.html`

## Sécurité Keycloak (realm partagé `MeteoSphere`, port `8180`)

**Aucun nouveau realm n'est créé** : on réutilise le realm `MeteoSphere` de la branche `Air_et_sante`.

### Ajouter uniquement le client `planificateur-voyages` dans le realm `MeteoSphere`
1. Ouvrez la console Keycloak (`http://localhost:8180`) → realm **`MeteoSphere`**.
2. **Clients → Import client** → importez [keycloak-client-planificateur-voyages.json](keycloak-client-planificateur-voyages.json) (qui configure les mappers `roles`, `userId` et `compteId`).
3. Dans le client **`planificateur-voyages` → Roles**, créez les deux rôles en minuscules : **`user`** et **`admin`**.
4. Dans **Users** :
   - **`ahmed`** (`userId=1`) → **Role mapping → Assign role → Client roles (`planificateur-voyages`)** → **`admin`**.
   - **`amine`** (`userId=2`) → **Role mapping → Assign role → Client roles (`planificateur-voyages`)** → **`user`**.
5. *(Recommandé)* Dans **Realm roles → `default-roles-meteosphere`**, ajoutez le rôle client `planificateur-voyages / user` pour les nouveaux utilisateurs inscrits.

### Droits d'accès appliqués
| Ressource | Public (sans token) | `user` | `admin` |
|---|---|---|---|
| `/api/destinations/**` | `GET` | `GET` | CRUD complet |
| `/api/destination-climates/**` | `GET` | `GET` | CRUD complet |
| `/api/activities/**` | `GET` | `GET` | CRUD complet |
| `/api/trips/**`, `/api/trip-stops/**`, `/api/trip-activities/**`, `/api/packing-items/**` | `401` | CRUD sur **ses propres** données (`userId` ou `compteId`) | Lire & supprimer tout (et accès complet) |
| `/api/actuator/**`, `/api/swagger-ui/**`, `/api/v3/api-docs/**` | `GET` | `GET` | `GET` |

## Communications inter-services

### Synchrone (OpenFeign + LoadBalancer)
| Client Feign | Service Eureka | Endpoint appelé | Rôle |
|---|---|---|---|
| `PrevisionClient` | `PREVISION` | `GET /api/forecasts`, `GET /api/cities` | Récupère la météo prévue pour les étapes du voyage |
| `RefugeClient` | `REFUGES` | `GET /api/shelters` | Trouve les abris ouverts à proximité (distance Haversine) |

Les erreurs distantes sont traduites par `GlobalExceptionHandler` : `404 Not Found` (`FeignException.NotFound`), `502 Bad Gateway` (`DecodeException`), `503 Service Unavailable` (`FeignException`), `409 Conflict` (`ConflictException`).

### Asynchrone (RabbitMQ — exchange `meteosphere.events`)
| Direction | Routing key | Queue dédiée | Rôle |
|---|---|---|---|
| **Consomme** | `forecast.updated` | `voyages.forecast.queue` | Met à jour le score météo et alerte en cas de prévision sévère |
| **Consomme** | `vigilance.level.changed` | `voyages.vigilance.queue` | Alerte les voyages actifs en zone ORANGE / ROUGE |
| **Consomme** | `air.quality.changed` | `voyages.air.queue` | Alerte les voyages actifs si qualité d'air MAUVAIS / TRES_MAUVAIS / DANGEREUX |
| **Publie** | `trip.weather.alert` | *(topic exchange)* | Publie une alerte voyage en JSON (tolérant aux pannes RabbitMQ) |

## Endpoints métiers ajoutés (en plus du CRUD complet)

- `GET /api/trips/{id}/weather` — Prévisions météo correspondant aux étapes du voyage
- `GET /api/trips/{id}/nearby-shelters?maxDistanceKm=25` — Abris ouverts proches des étapes
- `POST /api/trips/{id}/generate-packing-list` — Génération automatique de la valise selon météo/climat/type de destination
- `POST /api/trips/{id}/evaluate-weather` — Calcul du `scoreMeteo`, bascule automatique vers l'alternative pluie (`REMPLACEE`), et publication de `trip.weather.alert` si risque élevé

## Lancer les tests

Dans IntelliJ : onglet **Maven** → `PlanificateurDeVoyage` → **Lifecycle** → **`test`**.
