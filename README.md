# MeteoSphere — Microservice Ingestion

Ce dossier contient le microservice Ingestion, construit sur le modèle architectural du microservice Air et Santé fourni en référence.

## Technologies et structure

- Java 17, Spring Boot 4.1.1, Maven
- Spring Web, Spring Validation, Spring Security OAuth2 Resource Server / JWT
- Spring Data MongoDB
- Eureka Discovery Client
- Spring Boot Actuator et HealthIndicator MongoDB
- Spring AOP (journalisation et mesure de performance)
- Springdoc OpenAPI / Swagger
- RabbitMQ (publication facultative des événements `measurement.received`)

## Logique métier

Le microservice centralise la collecte et la traçabilité des données météo brutes.

1. L'administrateur configure les fournisseurs (`Provider`) et les zones surveillées (`MonitoredZone`).
2. Une collecte est déclenchée manuellement via `POST /api/ingestion-jobs/launch/{providerId}`.
3. Le service interroge Open-Meteo pour chaque zone active du fournisseur sélectionné.
4. La réponse JSON originale est enregistrée dans `raw_observations`, sans calcul ni transformation métier.
5. Chaque exécution est historisée dans `ingestion_jobs`.
6. Chaque échec de collecte est enregistré dans `ingestion_errors`.
7. Les observations enregistrées peuvent être publiées vers RabbitMQ si l'option est activée.
8. Le scheduler peut relancer les fournisseurs actifs selon leur fréquence configurée.

### Collections MongoDB

| Collection | Rôle |
|---|---|
| `providers` | Fournisseurs de données |
| `monitored_zones` | Zones géographiques à collecter |
| `ingestion_jobs` | Historique des exécutions |
| `raw_observations` | Réponses JSON brutes |
| `ingestion_errors` | Erreurs et suivi de traitement |

### Règles d'accès

- `ADMIN` ou `ADMINISTRATEUR` : gestion des fournisseurs et zones, gestion des observations, lancement/consultation/suppression des collectes, traitement des erreurs.
- `USER` : consultation des 100 observations les plus récentes via `/api/raw-observations/latest`.
- Toutes les routes métier exigent un JWT Keycloak. Swagger et Actuator sont accessibles sans authentification, comme dans le projet de référence.

## Démarrage local

Prérequis : JDK 17, MongoDB sur `localhost:27017`, Eureka sur `localhost:8761`, Keycloak sur `localhost:8180` si l'authentification est activée.

Dans PowerShell :

```powershell
cd "...\Backend\ingestion"
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Le service écoute sur `http://localhost:8082/api`.

Vérifications :
- `http://localhost:8082/api/actuator/health`
- `http://localhost:8082/api/actuator/info`
- `http://localhost:8082/api/swagger-ui.html`
- `http://localhost:8761` pour vérifier l'enregistrement Eureka.

## Première configuration via Swagger ou Postman

Créer un fournisseur :

```json
{
  "nom": "Open-Meteo",
  "urlBase": "https://api.open-meteo.com",
  "frequenceSecondes": 60,
  "actif": true
}
```

Créer une zone :

```json
{
  "nom": "Tunis",
  "latitude": 36.8065,
  "longitude": 10.1815,
  "actif": true
}
```

Copier les identifiants générés par MongoDB puis lancer :

```http
POST /api/ingestion-jobs/launch/{providerId}
```

La collecte appelle l'endpoint Open-Meteo `/v1/forecast` avec les coordonnées de chaque zone active. L'API externe doit être accessible depuis la machine.

## Planification automatique

Par défaut, le scheduler est désactivé afin d'éviter les appels réseau automatiques pendant la configuration.

Pour l'activer dans `application.properties` :

```properties
ingestion.scheduler.enabled=true
ingestion.scheduler.polling-ms=30000
```

Le scheduler vérifie les fournisseurs actifs toutes les 30 secondes et respecte `frequenceSecondes` depuis la dernière collecte.

## RabbitMQ

La publication est désactivée par défaut. Pour publier un événement après chaque observation enregistrée :

```properties
ingestion.messaging.enabled=true
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
```

Échange : `meteosphere.events`
Routing key : `measurement.received`

## Gateway

Le fichier `Backend/gateway/INGESTION-GATEWAY-ROUTE.txt` contient la route à ajouter dans le `GatewayApplication.java` existant. Ne pas recréer Eureka : le service s'enregistre auprès de l'instance déjà utilisée par le projet.

## Remarques d'intégration

- Le projet de référence utilise le claim JWT `roles` et le préfixe `ROLE_`. Le realm Keycloak doit donc fournir les rôles sous ce claim.
- Le code conserve les noms des propriétés utilisés par l'interface Angular existante : `idProvider`, `idZone`, `idJob`, `idObservation`, `idError`, `zoneId`, `dateReception`, `traite`.
- Le déclenchement manuel exécute une vraie collecte Open-Meteo. La collecte automatique est optionnelle.
- Les URLs d'Open-Meteo sont prévues pour le fournisseur Open-Meteo. Un adaptateur spécifique sera nécessaire pour un autre fournisseur ayant un format d'API différent.


## Frontend Angular intégré
Le dossier `Frontend/` reprend la structure et le design Angular du projet MeteoSphere fourni, avec le module Ingestion (administration des fournisseurs, zones, collectes, observations et erreurs, ainsi que consultation des observations côté utilisateur).

### Lancement
```powershell
cd Frontend
npm install
npm start
```
Puis ouvrir http://localhost:4200.

### Important
Le service Angular `features/ingestion/services/ingestion.service.ts` utilise actuellement des données fictives en mémoire (`Collection`). L'interface et la navigation sont intégrées, mais les écrans Ingestion ne sont pas encore connectés aux API REST du backend. L'API Gateway doit également être démarrée et sa route Ingestion configurée.


## Frontend Ingestion – communication API
Le frontend Angular Ingestion utilise désormais HttpClient pour appeler les endpoints REST du backend via le Gateway `http://localhost:8085/api`. Voir `Frontend/INGESTION-INTEGRATION.md` pour la liste des endpoints, l'authentification Keycloak et les étapes de démarrage.
