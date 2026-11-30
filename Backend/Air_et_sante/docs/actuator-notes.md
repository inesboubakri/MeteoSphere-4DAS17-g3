# Atelier — Observabilité avec Spring Boot Actuator (Air & Santé)

Le préfixe `/api` (`server.servlet.context-path`) s'applique aussi aux endpoints Actuator :
- http://localhost:8086/api/actuator/health
- http://localhost:8086/api/actuator/info
- http://localhost:8086/api/actuator/metrics

## Partie 1 : Mise en place

- `pom.xml` : dépendance `spring-boot-starter-actuator`.
- `application.properties` : endpoints `health,info,metrics` exposés, `show-details=always`,
  `eureka.client.healthcheck.enabled=true`, `management.info.env.enabled=true` et les propriétés `info.app.*`.

Eureka enregistre l'instance AIR-ET-SANTE avec :
- `healthCheckUrl` = `http://<ip>:8086/api/actuator/health`
- `statusPageUrl` = `http://<ip>:8086/api/actuator/info` (lien de l'instance dans le dashboard)

## Partie 2 : Lire l'état du microservice

### /actuator/health

Composants observés : `db` (PostgreSQL, `validationQuery: isValid()`), `diskSpace`, `discoveryComposite`
(`discoveryClient` + `eureka`), `livenessState`, `readinessState`, `ping`, `refreshScope`, `ssl`.
Un seul composant DOWN suffit à passer le service DOWN (code HTTP 503).

Remarque observée au démarrage : pendant les ~30 premières secondes, le composant `eureka` est DOWN
(« Remote status from Eureka server », `applications: {}`), car le client n'a pas encore téléchargé le
registre. Le service apparaît d'abord DOWN dans le dashboard, puis passe UP au heartbeat suivant.

### Panne de la base de données

Arrêter PostgreSQL (Services Windows → `postgresql-x64-17` → Arrêter), rappeler `/actuator/health` :
`db` passe DOWN, donc le service passe DOWN (503) et, grâce à `eureka.client.healthcheck.enabled=true`,
AIR-ET-SANTE passe DOWN dans le dashboard Eureka. Redémarrer PostgreSQL : le service repasse UP.

### /actuator/info

```json
{
  "app": {
    "name": "air-et-sante",
    "version": "1.0.0",
    "description": "Microservice de surveillance de la qualité de l'air et de conseils santé",
    "team": "Blossoms"
  }
}
```

### /actuator/metrics

- `/actuator/metrics` liste 63 métriques (mémoire, threads, disque, requêtes HTTP, pool de connexions...).
- `/actuator/metrics/jvm.memory.used` : `VALUE` ≈ 193 Mo (en octets).

**Question : Combien de requêtes HTTP Air & Santé a-t-il traitées (COUNT) ? Quelle est la durée de la requête
la plus lente (MAX) ? Que donne `/actuator/metrics/http.server.requests?tag=status:200` ?**

Réponse (après 5 appels `GET /api/air-zones` et 1 appel `GET /api/air-zones/999999`) :
- `COUNT` = 11 : toutes les requêtes HTTP traitées depuis le démarrage, y compris les appels aux endpoints
  Actuator eux-mêmes (`/actuator/health`, `/actuator/info`, `/actuator/metrics`...).
- `MAX` = 0,378 s : la requête la plus lente (la première, qui initialise Hibernate et la connexion à la base).
- `?tag=status:200` filtre la métrique sur les seules réponses 200 : `COUNT` = 11. Avec `?tag=status:404`,
  on obtient `COUNT` = 1, la requête sur la zone 999999 inexistante. Les tags disponibles (`uri`, `status`,
  `method`, `outcome`...) permettent aussi de filtrer par route, par exemple `?tag=uri:/air-zones`.
