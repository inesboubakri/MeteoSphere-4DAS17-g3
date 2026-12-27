# Intégration du frontend Ingestion avec le backend Spring Boot

## Communication HTTP mise en place

Le service Angular `features/ingestion/services/ingestion.service.ts` utilise maintenant `HttpClient` et les endpoints réels du microservice Ingestion, via le Gateway : `http://localhost:8085/api`.

| Écran / action | Méthode HTTP | Endpoint |
|---|---|---|
| Lister / créer / modifier / supprimer les fournisseurs | GET / POST / PUT / DELETE | `/providers` |
| Lister / créer / modifier / supprimer les zones | GET / POST / PUT / DELETE | `/monitored-zones` |
| Lister les collectes | GET | `/ingestion-jobs` |
| Lancer une collecte | POST | `/ingestion-jobs/launch/{providerId}` |
| Supprimer une collecte | DELETE | `/ingestion-jobs/{id}` |
| Lister les observations (admin) | GET | `/raw-observations` |
| Dernières observations (utilisateur) | GET | `/raw-observations/latest` |
| Modifier / supprimer une observation | PUT / DELETE | `/raw-observations/{id}` |
| Lister les erreurs | GET | `/ingestion-errors` |
| Marquer une erreur traitée / supprimer | PATCH / DELETE | `/ingestion-errors/{id}/processed` et `/ingestion-errors/{id}` |

Les réponses du backend alimentent des collections Angular réactives pour garder les tableaux, filtres, onglets et formulaires existants.

## Configuration du Gateway

Le Gateway de l'environnement du projet écoute sur le port `8085`, et Ingestion sur `8082`. Le fichier `Backend/gateway/INGESTION-GATEWAY-ROUTE.txt` contient la route `lb://INGESTION` à ajouter dans `GatewayApplication.java`. Cette route doit réellement être présente dans le projet Gateway démarré pour que l'URL Angular fonctionne.

Pour changer l'adresse, modifier `Frontend/src/app/features/ingestion/ingestion.config.ts`.

## Authentification

Le backend protège les endpoints avec Keycloak. L'intercepteur Angular ajoute automatiquement le header `Authorization: Bearer <token>` si un jeton est disponible dans `sessionStorage` sous la clé `meteosphere.access_token`.

Attention : le mécanisme de connexion fourni dans le frontend est encore une simulation locale et ne récupère pas de jeton Keycloak. Il faut donc brancher le login Keycloak (ou déposer temporairement un vrai access token pour tester) avant de pouvoir appeler les endpoints protégés. Le rôle du jeton doit contenir les rôles attendus par le backend (`ADMIN`, `ADMINISTRATEUR` ou `USER`).

Pour un test manuel avec un vrai jeton obtenu depuis Keycloak, ouvrir la console du navigateur et exécuter :

```js
sessionStorage.setItem('meteosphere.access_token', 'COLLER_ICI_UN_VRAI_ACCESS_TOKEN');
```

Puis recharger la page. Ne jamais utiliser un faux jeton ni publier un jeton réel.

## Démarrage

1. Démarrer MongoDB.
2. Démarrer Eureka sur `8761`.
3. Démarrer Keycloak sur `8180` et vérifier le realm `MeteoSphere`.
4. Démarrer le microservice Ingestion sur `8082`.
5. Démarrer le Gateway sur `8085` avec la route `lb://INGESTION`.
6. Démarrer le frontend avec `npm install` puis `npm start`.

## Limites à vérifier dans l'environnement

- Le build Angular n'a pas pu être exécuté ici car l'installation des dépendances npm n'a pas abouti dans l'environnement d'exécution.
- Le Gateway séparé n'était pas fourni comme projet source complet : la route fournie doit être ajoutée et testée dans ce projet.
- La configuration CORS doit autoriser l'origine `http://localhost:4200` au niveau du Gateway (ou du backend si accès direct).
- Le login Keycloak réel reste à connecter au frontend ; sans access token valide, le backend renverra `401` ou `403`.
