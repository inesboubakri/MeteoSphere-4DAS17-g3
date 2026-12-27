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

Ingestion et Stations & IoT sont développés dans leurs propres branches. Leurs pages existent déjà dans le front, avec des données fictives.

| Infrastructure | Rôle | Adresse |
|---|---|---|
| Config Server | Envoie à chaque service sa configuration, lue dans `Backend/config-repo` | http://localhost:8888/prevision/default |
| Eureka | Annuaire des services | http://localhost:8761 |
| API Gateway | Seule entrée du front, et Swagger de tous les services | http://localhost:8085/swagger-ui.html |
| Keycloak | Comptes et rôles `user` / `admin` (realm `MeteoSphere`) | http://localhost:8180 |
| RabbitMQ | Exchange `meteosphere.events` | http://localhost:15672 (Docker : 15673) |

## Lancer le projet

### Avec IntelliJ

Il faut Java 21, Python 3.12 ou plus, Node.js, PostgreSQL (bases `prevision_db` et `air_et_sante_db`), RabbitMQ et Docker. Redis est facultatif.

1. Neo4j et MySQL (port 3307) : `docker compose up -d neo4j mysql` dans `Backend`.
2. Keycloak : `Backend/keycloak/start-keycloak.bat`.
3. Tous les services : bouton **MeteoSphere** d'IntelliJ. L'ordre n'a pas d'importance, chaque service attend le Config Server.
4. Le site : `npm install`, puis `npm start` dans `Frontend` ; ouvrir http://localhost:4200.

### Avec Docker

```bash
# dans chaque dossier Java de Backend : config-server, eureka, Gateway, Prevision, air_et_sante, Planificateur de voyage, Signalements_vigilance
./mvnw clean package -DskipTests
# puis dans Backend : tout le projet, front compris
docker compose up -d --build
```

Comptes de test : `ahmed` / `ahmed` (admin) et `amine` / `amine` (utilisateur).

## Configuration

`Backend/config-repo/application.properties` est commun à tous les services ; un fichier par service le complète. Pour changer une valeur sans redémarrer : modifier le fichier, puis demander au service de le relire. Exemple avec `prevision.consensus.ecart-max` :

```bash
curl -X POST http://localhost:8083/api/actuator/refresh
```

Les clés privées (Gemini, Gmail) ne vont **jamais** dans `config-repo`. Elles restent dans un fichier `secrets.properties` à côté du `pom.xml` du service, ignoré par Git. Sans ce fichier, tout fonctionne sauf les emails et la rédaction par IA.

```properties
gemini.api.key=...
```

## Communication entre les services

### Synchrone (OpenFeign, à travers Eureka)

| Appelant | Appelé | Pourquoi | Si le service appelé est en panne |
|---|---|---|---|
| Air & Santé | Prévisions | Vent d'une zone | Dernier vent reçu par RabbitMQ |
| Voyages | Prévisions | Météo d'un voyage | Dernières prévisions reçues |
| Voyages | Refuges | Abris proches des étapes | Derniers abris reçus |
| Prévisions | Ingestion | Précision d'un modèle | Erreur 503 : une précision ne s'invente pas |
| Prévisions | Open-Meteo | Prévisions réelles des modèles ECMWF, GFS et ICON | Prévisions déjà enregistrées |
| Refuges | Signalements & Vigilance | Danger d'une zone | La demande d'aide est enregistrée sans le danger |
| Signalements & Vigilance | Prévisions | Vérifier un signalement | Erreur 503 : pas de vérification |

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

Chaque service qui lit un événement a sa propre queue. `zoneId` est le code de la ville (`TUN`), suivi si besoin d'un numéro (`TUN-01`). Exemple `measurement.received` :

```json
{
  "source": "iot",
  "sourceId": "station-12",
  "zoneId": "TUN",
  "type": "temperature",
  "value": 18.5,
  "unit": "C",
  "timestamp": "2026-12-26T10:00:00Z"
}
```

## Tests

| Dossier | Commande |
|---|---|
| Services Java | `./mvnw test` (Air & Santé a besoin de PostgreSQL) |
| `Backend/Refuges_entraide` | `.venv\Scripts\python manage.py test` |
| `Frontend` | `npm test -- --watch=false` |
