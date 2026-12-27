# Signalements & Vigilance (notifications en fonctionnalité)

Microservice n°5 de MeteoSphere : **Spring Boot + MySQL**, enregistré dans **Eureka**, documenté avec **Swagger**, testable avec **Postman**.

| | |
|---|---|
| Nom Eureka | `SIGNALEMENTS-VIGILANCE` (`spring.application.name=signalements-vigilance`) |
| Port | `8084`, adresses sous `/api` |
| Base | MySQL `meteosphere_signalements` (tests : H2) |
| Swagger UI | http://localhost:8084/api/swagger-ui.html |
| Actuator | `/actuator/health`, `/actuator/info`, `/actuator/metrics` |

## Lancer

Voir le README du projet : MySQL avec `docker compose up -d mysql` dans `Backend` (port 3307, root / root), puis le bouton
**MeteoSphere** d'IntelliJ. La configuration est dans `Backend/config-repo/signalements-vigilance.properties`.
La base est remplie par des données de démonstration au premier démarrage (`app.seed.enabled=true`).

**Vérifier Eureka** : recharger http://localhost:8761 → `SIGNALEMENTS-VIGILANCE` apparaît (UP) en moins de 30 s.
Le statut vient d'Actuator (`eureka.client.healthcheck.enabled=true`) : si MySQL tombe, l'instance passe DOWN.

## Tester

* **Swagger** : http://localhost:8084/api/swagger-ui.html (endpoints regroupés par tag, essai direct avec « Try it out »).
* **Postman** : importer `postman/MeteoSphere-Signalements-Vigilance.postman_collection.json`, puis *Run collection*
  (55 requêtes avec scripts de test, à exécuter dans l'ordre : elles enchaînent les identifiants).
* **Tests automatiques** : `./mvnw test` (H2 en mémoire, sans Eureka ni MySQL).

## Les 8 tables et leur CRUD

| Table | Endpoints |
|---|---|
| `reports` | `POST/GET /reports`, `GET/PUT/DELETE /reports/{id}`, `PATCH /reports/{id}/status` |
| `report_photos` | `POST/GET /reports/{id}/photos`, `GET/PUT/DELETE /photos/{id}` |
| `comments` | `POST/GET /reports/{id}/comments`, `GET/PUT/DELETE /comments/{id}` |
| `votes` | `POST/GET /reports/{id}/votes`, `GET/PUT/DELETE /votes/{id}` |
| `badges` | `POST/GET /badges`, `GET/PUT/DELETE /badges/{id}` |
| `vigilance_zones` | `POST/GET /vigilance/zones`, `GET/PUT/DELETE /vigilance/zones/{id}`, `POST /vigilance/zones/recompute`, `GET /vigilance/map` (GeoJSON) |
| `official_bulletins` | `POST/GET /bulletins`, `GET/PUT/DELETE /bulletins/{id}` |
| `notification_subscriptions` | `POST/GET /subscriptions`, `GET/PUT/DELETE /subscriptions/{id}` |

Filtres et tris : `GET /reports?zone=&type=&statut=&userId=&from=&to=&sort=recent|votes|graves|fiabilite&page=&size=`,
`/vigilance/zones?zone=&type=&niveau=&sort=indice|recent|zone`, `/bulletins?activeOnly=true`, etc.
Statistiques : `GET /stats/reports` (par statut, type, zone, taux de validation, contributeurs les plus fiables).

## Fonctionnalités avancées (logique métier)

1. **Détection de doublons** : même zone, même type, rayon de 1 km, 24 h → `duplicateOf` renseigné, +5 de fiabilité à l'original.
2. **Score de fiabilité** (0-100) : 50 (60 si l'auteur est « contributeur fiable »), +5 par doublon, ±10 par vote (×2 pour un contributeur fiable). Pas de vote sur son propre signalement.
3. **Vigilance par zone** : indice = Σ gravité × 4 × fiabilité des signalements *validés* des dernières 24 h (doublons exclus), plancher imposé par un bulletin officiel actif. Vert 0-39, jaune 40-59, orange 60-79, rouge 80-100. Recalcul automatique à chaque validation, vote, bulletin ou suppression.
4. **Notifications** (fonctionnalité du service, pas un service à part) : quand le niveau d'une zone change, ou qu'un signalement grave (≥ 4) est validé, les abonnés de la zone (type de risque + canal APPLICATION / WEBSOCKET / EMAIL) sont notifiés. Consulter `GET /notifications?userId=`.
5. **Badges** attribués à la validation : 1 → `PREMIER_SIGNALEMENT`, 5 → `CONTRIBUTEUR_FIABLE`, 10 → `SENTINELLE`.

## Sécurité et communications

* **Keycloak** : `userId` vient toujours du token. Chacun modifie seulement ses lignes ; l'admin modère, publie les bulletins et gère les zones.
* **Zones** : `TUN-01` et `Tunis` sont enregistrés sous le code commun `TUN`.
* **OpenFeign** : `GET /reports/{id}/verification` compare un signalement aux prévisions (disjoncteur, 503 si Prévisions est arrêté).
* **RabbitMQ, publiés** : `report.created`, `vigilance.level.changed`.
* **RabbitMQ, lus** : `forecast.updated` (vent ≥ 60 km/h, pluie ≥ 20 mm, ≥ 40 °C), `air.quality.changed` et `measurement.received`
  créent un bulletin automatique avec une date de fin, donc le niveau redescend tout seul. `help.requested` critique prévient les abonnés de la zone.

## Limite

* Aucun email n'est envoyé : les notifications sont enregistrées en base et affichées dans la cloche du site.
