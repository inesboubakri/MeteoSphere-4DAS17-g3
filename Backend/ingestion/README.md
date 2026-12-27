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
- RabbitMQ (`measurement.received`, `collection.request`)

## Logique métier

Le microservice centralise la collecte et la traçabilité des données météo brutes.

1. L'administrateur configure les fournisseurs (`Provider`) et les zones surveillées (`MonitoredZone`).
2. Une collecte est déclenchée manuellement via `POST /api/ingestion-jobs/launch/{providerId}`.
3. Le service interroge le fournisseur (Open-Meteo ou OpenWeather) pour chaque zone active.
4. La réponse JSON originale est enregistrée dans `raw_observations`, sans calcul ni transformation métier.
5. Chaque exécution est historisée dans `ingestion_jobs`.
6. Chaque échec de collecte est enregistré dans `ingestion_errors`.
7. Chaque mesure est publiée dans RabbitMQ (`measurement.received`).
8. Le scheduler relance les fournisseurs actifs selon leur fréquence (Open-Meteo : 30 minutes).

### Collections MongoDB

| Collection | Rôle |
|---|---|
| `providers` | Fournisseurs de données |
| `monitored_zones` | Zones géographiques à collecter |
| `ingestion_jobs` | Historique des exécutions |
| `raw_observations` | Réponses JSON brutes |
| `ingestion_errors` | Erreurs et suivi de traitement |

Observations, collectes et erreurs sont supprimées après 7 jours.

### Règles d'accès

- Utilisateur connecté : dernières observations, observations d'une zone, zones surveillées, seuils des polluants.
- `admin` : tout le reste (sources, zones, collectes, corrections, erreurs).

## Lancer

Voir le README du projet : MongoDB avec `docker compose up -d mongo` dans `Backend`, puis le bouton **MeteoSphere** d'IntelliJ.
La configuration est dans `Backend/config-repo/ingestion.properties`. Au premier démarrage, les 25 zones et la source Open-Meteo
sont ajoutées, et la première collecte part 20 secondes plus tard. OpenWeather est facultatif : il demande la variable
d'environnement `OPENWEATHER_API_KEY`.

## Communications

- **Zones** : l'identifiant d'une zone est le code commun à tous les microservices (`TUN`).
- **OpenFeign** : `GET /airsante/pollutants` lit les seuils d'Air & Santé (disjoncteur, 503 s'il est arrêté).
- **Appelé par Prévisions** : `GET /raw-observations?zoneId=TUN`, pour calculer la précision d'un modèle.
- **RabbitMQ, publié** : `measurement.received`, un message par mesure (`temperature`, `humidity`, `wind_speed`, `precipitation`, `pressure`).
- **RabbitMQ, lu** : `collection.request` lance une collecte, sauf s'il y en a eu une dans les 5 dernières minutes.
