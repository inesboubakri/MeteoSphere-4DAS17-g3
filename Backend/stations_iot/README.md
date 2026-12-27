# MeteoSphere — Microservice Stations & IoT

Gère les stations météo installées sur le terrain, reçoit les mesures de leurs capteurs et les transmet aux autres services.

- **Technologie :** Spring Boot WebFlux (non bloquant), MongoDB réactif, port 8088, base `stations_db`.
- **Configuration :** `Backend/config-repo/stations-iot.properties`, envoyée par le Config Server.
- **Swagger :** http://localhost:8088/api/swagger-ui.html, ou « Stations » dans celui du Gateway.

## Le chemin d'une mesure

1. Elle arrive en HTTP (`POST /api/measurements`) ou en MQTT (`meteosphere/stations/{idStation}/measurements`).
2. Elle est contrôlée : capteur connu et pas en maintenance, valeur possible pour son type, date des dernières 24 heures.
3. Elle est enregistrée. Dix valeurs identiques à la suite : le capteur est déclaré bloqué (sauf la pluie).
4. Si le capteur fonctionne, elle est publiée dans `measurement.received`.

```json
{ "idSensor": "c5", "valeur": 85 }
```

## Adresses et droits

| Adresse | Visiteur | Utilisateur | Admin |
|---|---|---|---|
| `/api/stations` | Lire | Lire | Tout |
| `/api/stations/{id}/stats` | – | Lire | Lire |
| `/api/sensors` | – | Lire | Tout |
| `/api/measurements` | – | Lire | Envoyer, corriger, supprimer |
| `/api/maintenance-interventions` | – | – | Tout |

Un vrai capteur utilise le client Keycloak `capteurs` : il ne peut qu'envoyer des mesures.

```bash
curl -d grant_type=client_credentials -d client_id=capteurs -d client_secret=capteurs-secret-dev http://localhost:8180/realms/MeteoSphere/protocol/openid-connect/token
```

## Communication

| Type | Avec | Pourquoi |
|---|---|---|
| Synchrone | Ingestion, `GET /api/monitored-zones/{code}` | Vérifier la zone d'une station. Ingestion arrêté : 503 |
| Synchrone | Ingestion, `GET /api/raw-observations/latest` | Donner au simulateur la vraie météo |
| Asynchrone | Publie `measurement.received` | Lu par Prévisions, Air & Santé, Signalements & Vigilance |

OpenFeign est bloquant, donc incompatible avec WebFlux. `IngestionClient` utilise son équivalent dans Spring, `@HttpExchange`, avec le même disjoncteur Resilience4j. Le service appelle Ingestion avec son propre compte Keycloak.

## Simulateur et pannes

- **Simulateur :** toutes les 5 minutes, une mesure pour chaque capteur « simulé ». Elle part de la météo réelle lue dans Ingestion, avec un petit écart. Sans Ingestion, il attend. Les polluants ne sont pas simulés.
- **Panne :** un capteur passe hors ligne s'il est silencieux depuis 30 minutes, bloqué sur une valeur, ou s'il envoie une valeur impossible. Une bonne mesure le remet en ligne.
- **Statistiques :** minimum, maximum, moyenne et disponibilité (heures avec au moins une mesure) sur 24 heures.

## MQTT

RabbitMQ lit le MQTT avec un plugin déjà installé. Docker l'active seul. Avec RabbitMQ installé sur le PC, une seule fois, dans un terminal administrateur ouvert dans son dossier `sbin` :

```powershell
.\rabbitmq-plugins.bat enable rabbitmq_mqtt
```

Port 1883, compte `guest` / `guest`. Sans ce plugin, tout le reste fonctionne.
