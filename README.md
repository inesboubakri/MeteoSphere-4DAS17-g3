# MeteoSphere

MeteoSphere est une plateforme météo : prévisions, qualité de l'air, voyages et entraide pendant une catastrophe, réunis sur un seul site. Projet d'équipe 4DAS17, un microservice par membre et un microservice commun.

## Architecture

```text
Angular (4200) ──► API Gateway (8085) ──► microservices ──► une base par microservice
                        │                     │   │
                   Eureka (8761)              │   └── RabbitMQ (5672) : messages asynchrones
                   Config Server (8888) ──────┘
                   Keycloak (8180) : connexion et rôles
```

Les diagrammes sont dans [Documentation/Diagrams](Documentation/Diagrams).

| Microservice | Dossier | Technologie | Base de données | Port |
|---|---|---|---|---|
| Refuges & Entraide (commun) | `Backend/Refuges_entraide` | Django REST | SQLite | 8081 |
| Prévisions | `Backend/Prevision` | Spring Boot | PostgreSQL + cache Redis | 8083 |
| Air & Santé | `Backend/air_et_sante` | Spring Boot | PostgreSQL | 8086 |
| Planificateur de voyages | `Backend/Planificateur de voyage` | Spring Boot | Neo4j | 8087 |
| Signalements & Vigilance | `Backend/Signalements_vigilance` | Spring Boot | MySQL | 8084 |
| Ingestion | `Backend/ingestion` | Spring Boot | MongoDB | 8082 |
| Stations & IoT | `Backend/stations_iot` | Spring Boot WebFlux | MongoDB | 8088 |

| Infrastructure | Rôle | Adresse |
|---|---|---|
| Config Server | Envoie à chaque service sa configuration, lue dans `Backend/config-repo` | http://localhost:8888/prevision/default |
| Eureka | Annuaire des services | http://localhost:8761 |
| API Gateway | Seule entrée du front, et Swagger de tous les services | http://localhost:8085/swagger-ui.html |
| Keycloak | Comptes et rôles `user` / `admin` (realm `MeteoSphere`) | http://localhost:8180 |
| RabbitMQ | Exchange `meteosphere.events` | http://localhost:15672 (Docker : 15673) |
| Zipkin | Trajet de chaque requête entre les services | http://localhost:9411 |

## Lancer le projet

### Avec IntelliJ

Il faut Java 21, Python 3.12 ou plus, Node.js, PostgreSQL (bases `prevision_db` et `air_et_sante_db`), RabbitMQ et Docker. Redis est facultatif.

1. Neo4j, MySQL (port 3307), MongoDB et Zipkin : `docker compose up -d neo4j mysql mongo zipkin` dans `Backend`.
2. Keycloak : `Backend/keycloak/start-keycloak.bat`. Si le realm `MeteoSphere` existait déjà, lancer aussi `update-realm.bat` une fois, pour ajouter les nouveaux services.
3. Tous les services : bouton **MeteoSphere** d'IntelliJ. L'ordre n'a pas d'importance, chaque service attend le Config Server.
4. Le site : `npm install`, puis `npm start` dans `Frontend` ; ouvrir http://localhost:4200.

### Avec Docker

Il suffit de Docker Desktop. Arrêter avant les services lancés par IntelliJ, `ng serve` et Keycloak : les ports sont les mêmes.

```bash
# dans Backend : tout le projet, front compris
docker compose up -d --build
```

- Les `.jar` sont construits dans les images : compter plusieurs minutes la première fois.
- Les bases de Prévisions et de Voyages sont remplies au premier démarrage ; le conteneur `neo4j-seed` s'arrête ensuite, c'est normal.
- Les microservices n'ont pas de port ouvert sur le PC : tout passe par le Gateway (8085).
- Deux instances de Prévisions, pour voir le load balancing : `docker compose up -d --scale prevision=2`.

Comptes de test : `ahmed` / `ahmed` (admin) et `amine` / `amine` (utilisateur).

## Configuration

`Backend/config-repo/application.properties` est commun à tous les services ; un fichier par service le complète. Pour changer une valeur sans redémarrer : modifier le fichier, puis demander au service de le relire. Exemple avec `prevision.consensus.ecart-max` :

```bash
curl -X POST http://localhost:8083/api/actuator/refresh
# avec Docker, dans Backend :
docker compose exec prevision curl -X POST http://localhost:8083/api/actuator/refresh
```

Les clés privées (Gemini, Gmail) ne vont **jamais** dans `config-repo`. Elles restent dans un fichier `secrets.properties` à côté du `pom.xml` du service, ignoré par Git. Sans ce fichier, tout fonctionne sauf les emails et la rédaction par IA.

```properties
gemini.api.key=...
```

## Suivre une requête (Zipkin)

Chaque requête reçoit un identifiant de trace, transmis de service en service dans l'en-tête `traceparent`, par HTTP (OpenFeign) et par RabbitMQ. Exemple : ouvrir une zone d'air sur le site, puis http://localhost:9411, « Run query » : la trace montre Gateway → Air & Santé → Prévisions, avec la durée de chaque étape. L'onglet « Dependencies » dessine la carte des services.

- Services Spring : `spring-boot-starter-zipkin` et `feign-micrometer`, réglés une seule fois dans `config-repo/application.properties`.
- Refuges (Django) : `refuges/tracage.py`.
- Zipkin garde les traces en mémoire et n'est pas indispensable : s'il est arrêté, le site fonctionne normalement.

## Tests automatiques (GitHub Actions)

`.github/workflows/tests.yml` lance les tests des 10 programmes du backend, puis les tests et le build du front, à chaque push sur `main` ou `integration` et à chaque pull request. Résultat dans l'onglet **Actions** du dépôt.

## Communication entre les services

### Synchrone (OpenFeign, à travers Eureka)

Stations & IoT utilise `@HttpExchange`, l'équivalent non bloquant, car OpenFeign ne fonctionne pas avec WebFlux.

| Appelant | Appelé | Pourquoi | Si le service appelé est en panne |
|---|---|---|---|
| Air & Santé | Prévisions | Vent d'une zone | Dernier vent reçu par RabbitMQ |
| Voyages | Prévisions | Météo d'un voyage | Dernières prévisions reçues |
| Voyages | Refuges | Abris proches des étapes | Derniers abris reçus |
| Prévisions | Ingestion | Précision d'un modèle | Erreur 503 : une précision ne s'invente pas |
| Prévisions | Open-Meteo | Prévisions réelles des modèles ECMWF, GFS et ICON | Prévisions déjà enregistrées |
| Refuges | Signalements & Vigilance | Danger d'une zone | La demande d'aide est enregistrée sans le danger |
| Signalements & Vigilance | Prévisions | Vérifier un signalement | Erreur 503 : pas de vérification |
| Ingestion | Air & Santé | Polluants et seuils d'alerte | Erreur 503 : un seuil ne s'invente pas |
| Stations & IoT | Ingestion | Vérifier la zone d'une station ; vraie météo pour le simulateur | Erreur 503 : une zone ne se devine pas ; le simulateur attend |

Dans les services Spring, un disjoncteur (Resilience4j) arrête d'appeler un service en panne pendant 30 secondes. Son état est visible dans `/api/actuator/health`.

### Asynchrone (RabbitMQ)

| Événement | Publié par | Lu par |
|---|---|---|
| `forecast.updated` | Prévisions | Air & Santé, Voyages, Signalements & Vigilance |
| `air.quality.changed` | Air & Santé | Voyages, Refuges, Signalements & Vigilance |
| `trip.weather.alert` | Voyages | (abonnés à venir) |
| `help.requested` | Refuges | Signalements & Vigilance |
| `measurement.received` | Ingestion, Stations & IoT | Prévisions, Air & Santé, Signalements & Vigilance |
| `vigilance.level.changed` | Signalements & Vigilance | Voyages, Refuges |
| `report.created` | Signalements & Vigilance | (abonnés à venir) |
| `collection.request` | Prévisions, après chaque import | Ingestion |

Chaque service qui lit un événement a sa propre queue. `zoneId` est le code de la ville (`TUN`), suivi si besoin d'un numéro (`TUN-01`). Exemple `measurement.received` :

```json
{
  "source": "iot",
  "sourceId": "station-12",
  "zoneId": "TUN",
  "type": "temperature",
  "value": 18.5,
  "unit": "°C",
  "timestamp": "2026-12-26T10:00:00Z"
}
```

### Effet de chaque mesure

Stations & IoT publie une mesure par message, reçue d'un capteur en HTTP ou en MQTT ([détails](Backend/stations_iot/README.md)). `timestamp` est en UTC.

| `type` | `unit` | Effet |
|---|---|---|
| `temperature` | `°C` | Prévisions corrige ses températures ; Signalements surveille la canicule |
| `wind_speed` | `km/h` | Signalements : vent fort dès 60, rouge dès 80 ; Air & Santé : vent mesuré de la zone |
| `precipitation` | `mm` | Signalements : inondation dès 20, rouge dès 50 |
| `pm25`, `pm10`, `no2`, `so2`, `co`, `o3` | `µg/m3` | Air & Santé ajoute un relevé |
| `humidity`, `pressure`, `co2` | `%`, `hPa`, `ppm` | Aucun pour l'instant |

## Tests

| Dossier | Commande |
|---|---|
| Services Java | `./mvnw test` (Air & Santé a besoin de PostgreSQL) |
| `Backend/Refuges_entraide` | `.venv\Scripts\python manage.py test` |
| `Frontend` | `npm test -- --watch=false` |
