# Plan de test et de démonstration — Air & Santé

Chaque étape indique **quoi faire**, **ce qu'il faut voir** et **quoi dire** au professeur.
Les explications complètes sont dans [guide.md](guide.md).

## Sommaire

1. [Avant la soutenance](#1-avant-la-soutenance)
2. [Démarrer dans le bon ordre](#2-démarrer-dans-le-bon-ordre)
3. [Vérifier que tout est prêt](#3-vérifier-que-tout-est-prêt)
4. [Démo visiteur et inscription](#4-démo-visiteur-et-inscription)
5. [Démo admin : CRUD, recherche, tri](#5-démo-admin--crud-recherche-tri)
6. [Démo API externe](#6-démo-api-externe)
7. [Démo user : profil, conseils, vent](#7-démo-user--profil-conseils-vent)
8. [Démo asynchrone](#8-démo-asynchrone)
9. [Démo synchrone et panne](#9-démo-synchrone-et-panne)
10. [Postman : droits, DTO, relations, Observer](#10-postman--droits-dto-relations-observer)
11. [Schedulers](#11-schedulers)
12. [Deux instances, Actuator, Swagger](#12-deux-instances-actuator-swagger)
13. [En cas de problème](#13-en-cas-de-problème)
14. [Version courte : 10 minutes](#14-version-courte--10-minutes)

---

## 1. Avant la soutenance

- [ ] Internet fonctionne (nécessaire pour Open-Meteo).
- [ ] Les services Windows **PostgreSQL** et **RabbitMQ** sont démarrés.
- [ ] Les bases `air_et_sante_db` et `prevision_db` existent.
- [ ] Postman contient la collection `Backend/air_et_sante/postman/Workflow complet Keycloak.postman_collection.json`.
- [ ] Les identifiants sont sous la main :
  - `ahmed` (admin) et `amine` (user) : mots de passe dans `Backend/keycloak/MeteoSphere-realm.json` ;
  - console Keycloak : identifiants dans `Backend/keycloak/start-keycloak.bat` ;
  - RabbitMQ : `guest` / `guest`.
- [ ] **Une seule fois** : Keycloak démarré, double-clic sur `Backend/keycloak/update-realm.bat`. Sans cela, l'inscription ne marche pas sur un royaume déjà créé.
- [ ] Deux fenêtres : une normale pour ahmed, une **privée** pour amine. Deux onglets de la même fenêtre partagent la même session Keycloak.

> Fais une répétition complète la veille.

## 2. Démarrer dans le bon ordre

| # | Quoi | Comment | Prêt quand |
|---|---|---|---|
| 1 | Keycloak (8180) | Double-clic sur `Backend/keycloak/start-keycloak.bat` | `http://localhost:8180` s'ouvre |
| 2 | Eureka (8761) | Lancer l'application dans IntelliJ | `http://localhost:8761` s'ouvre |
| 3 | Prévisions (8083) | IntelliJ, avec les réglages ci-dessous | `Started PrevisionApplication` |
| 4 | Air & Santé (8086) | Lancer `AirEtSanteApplication` | `Started AirEtSanteApplication` |
| 5 | Air & Santé, 2ᵉ instance (8096) | Dupliquer la configuration, *Program arguments* : `--server.port=8096` | `Started AirEtSanteApplication` |
| 6 | Gateway (8080) | Lancer `GatewayApplication` | `Started GatewayApplication` |
| 7 | Angular (4200) | `npm start` dans le dossier `Frontend` | `http://localhost:4200` s'ouvre |

**Réglages de Prévisions dans IntelliJ**

- *Project SDK* : JDK 21 ou plus (le JDK 27 est installé). Le JDK 17 ne suffit pas.
- *Environment variables* : `SPRING_DATASOURCE_PASSWORD=` suivi de **ton** mot de passe PostgreSQL. Celui de Mehdi est différent, et cette variable évite de modifier son code. Sans IntelliJ : `Backend/start-prevision.bat` le fait pour toi (fichier local, pas dans le dépôt).

**Attends ensuite environ 90 secondes.** Le Gateway et Feign doivent recevoir l'annuaire d'Eureka ; avant, un 503 est normal.

## 3. Vérifier que tout est prêt

| Ouvrir | Il faut voir |
|---|---|
| `http://localhost:8761` | `AIR-ET-SANTE` (2 instances), `PREVISION`, `GATEWAY`, tous **UP** |
| `http://localhost:8086/api/actuator/health` | `"status":"UP"`, avec le nombre de zones et de polluants |
| `http://localhost:15672`, onglet **Queues** | `airQualityQueue`, `measurementQueue`, `forecastQueue` |

**À dire :** « Chaque microservice s'inscrit dans Eureka. Le Gateway ne connaît aucune adresse en dur, il les demande à l'annuaire. »

## 4. Démo visiteur et inscription

### Visiteur

| Faire | Voir |
|---|---|
| Ouvrir `http://localhost:4200/qualite-air` sans se connecter | « Vous êtes visiteur », avec **Se connecter** et **Créer un compte** |
| Ouvrir `http://localhost:8080/api/air-zones` | Erreur **401** : le Gateway exige un token |
| Ouvrir `http://localhost:4200/admin` | Renvoi vers la page de connexion |

**À dire :** « Un visiteur est quelqu'un sans token. Le Gateway de l'atelier bloque toutes les données sans token. »

### Analyses et recherches

Il faut être connecté : **Air & santé** → **Analyses et recherches**.

| Onglet | Faire | Ce que ça prouve |
|---|---|---|
| Rapports | Regarder les moyennes, changer le nombre de zones | JPQL avec `AVG`, `COUNT` et `GROUP BY` |
| Relevés par période | Une zone, un polluant, deux dates | JPQL avec paramètres |
| Relevés par indice | *Bon* → **Suivant** | Pagination faite par Spring (`Pageable`) |
| Zones, Sources, Conseils | Une recherche dans chacun | Query Methods |

Astuce : avec F12, onglet **Réseau**, on voit une requête à chaque recherche. Le tri ne se fait donc pas dans le navigateur.

### Inscription

| # | Faire | Voir |
|---|---|---|
| 1 | **Inscription** → **Créer mon compte** | Redirection vers `localhost:8180`, aux couleurs de MeteoSphere |
| 2 | Nom d'utilisateur `amine`, le reste correct | Keycloak refuse : le nom existe déjà |
| 3 | Un nouveau nom et un autre email | Retour dans Angular, connecté dans l'espace utilisateur |
| 4 | Console Keycloak → royaume **MeteoSphere** → **Users** | Le nouveau compte |
| 5 | Ouvrir ce compte → **Role mapping** (décocher *Hide inherited roles*) | Le rôle `user`, donné automatiquement |

**À dire :** « Comme dans l'atelier, l'application redirige vers Keycloak, qui crée le compte et renvoie un token. »

## 5. Démo admin : CRUD, recherche, tri

Fenêtre normale.

### Connexion

1. Page **Connexion** → **Se connecter** : l'adresse devient `localhost:8180`, c'est Keycloak.
2. Essaie un mauvais mot de passe : Keycloak refuse.
3. Connecte-toi avec `ahmed`. Tu reviens dans l'espace d'administration.
4. Dans le menu, clique sur **Air & santé**.

**À dire :** « Angular redirige vers Keycloak, qui vérifie le mot de passe et renvoie un token signé contenant le rôle. »

### CRUD d'une zone

Astuce : ouvre les outils du navigateur (F12), onglet **Réseau**. On voit l'appel à `localhost:8080` et l'en-tête `Authorization: Bearer …`.

| # | Faire | Voir |
|---|---|---|
| 1 | Onglet **Zones** → **+ Ajouter** → **Enregistrer** sans rien remplir | « Ce champ est obligatoire. » |
| 2 | Nom `Nabeul plage`, un type, latitude `36.45`, longitude `10.73` → **Enregistrer** | La zone est dans le tableau (**POST 201**) |
| 3 | Taper `nabeul` dans **Rechercher…** | Une seule ligne |
| 4 | Effacer, puis cliquer deux fois sur le titre **Nom** | Tri croissant, puis décroissant |
| 5 | **Modifier** `Nabeul plage`, changer le nom | Le nouveau nom s'affiche (**PUT 200**) |
| 6 | Déplier la ligne avec **+** | Les tableaux *Sources de pollution* et *Relevés* de cette zone |
| 7 | Ajouter une source | Elle apparaît sous la zone (relation **ManyToOne**) |

Garde cette zone : elle sert à l'étape suivante.

### Créer un relevé à la main

1. Déplie `Nabeul plage` → **Relevés** → **+ Ajouter**.
2. Choisis un polluant, une concentration au-dessus de son seuil, la date d'aujourd'hui, la source *Capteur*. Laisse l'indice vide.
3. **Voir** : l'indice est calculé par le serveur et **Seuil dépassé** vaut *Oui*. La console affiche les alertes de l'**Observer**.
4. Recommence avec une date en 2030 : « La date de mesure ne peut pas être dans le futur ». C'est la validation du backend.

### Affecter et désaffecter

1. Onglet **Sources** → déplie une source avec **+**.
2. **+ Affecter un polluant** : il apparaît dans *Polluants émis* (**ManyToMany**).
3. **Désaffecter** : il disparaît, mais le polluant existe toujours.
4. Même chose avec **Zone de la source** (**ManyToOne**).

### Les autres onglets

- **Polluants et seuils** : déplie un polluant pour voir ses **conseils santé**.
- **Profils santé** : la liste montre le numéro de l'utilisateur, pas son profil, pour respecter sa vie privée.
- **Statistiques anonymes** : nombre de personnes par profil, sans identité.

## 6. Démo API externe

| # | Faire | Voir |
|---|---|---|
| 1 | Sur la ligne `Nabeul plage`, cliquer sur **Importer Open-Meteo** | Une courte attente |
| 2 | Déplier la zone avec **+** | Un relevé par polluant connu, source `API`, indice calculé |
| 3 | Regarder la console d'Air & Santé (8086 **ou** 8096) | `[OpenMeteoClient#getAirQuality] ---> GET https://air-quality-api.open-meteo.com/...` |
| 4 | Même console | `Notification envoyée à RabbitMQ : Qualité de l'air : Nabeul plage - …` |

**À dire :** « Ce sont de vraies données. L'import réutilise la création normale d'un relevé, donc l'indice, les alertes et le message RabbitMQ suivent automatiquement. »

Pour finir, **supprime** `Nabeul plage` : ses relevés et sa source partent avec elle (**cascade**).

## 7. Démo user : profil, conseils, vent

### Préparer un cas intéressant (ahmed)

Dans **Zones**, déplie `Tunis centre`. Sur le relevé **PM2.5 le plus récent**, clique sur **Corriger**, mets la concentration à `20` et laisse l'indice sur *Bon*.

### Côté user

Fenêtre privée, connexion avec `amine`.

| # | Faire | Voir |
|---|---|---|
| 1 | Menu **Air & santé** | La carte et les zones |
| 2 | **Créer mon profil** → *Asthmatique* → **Enregistrer** | Le profil et ses conseils |
| 2 bis | **Modifier** → **+ Affecter un polluant** → PM2.5 | Il est surveillé : une étoile ★ le signale dans les conseils |
| 3 | Sur `Tunis centre`, cliquer sur **Détails** | Cinq cartes : qualité actuelle, historique, sources, vent, conseils |
| 4 | Comparer PM2.5 dans *Qualité actuelle* et dans *Conseils pour vous* | **Bon** dans l'une, **Moyen** dans l'autre, avec « Évitez les efforts intenses en extérieur. » |
| 5 | Lire la carte **Vent prévu** | Vitesse, ville et date venant de Prévisions |
| 6 | Ouvrir `http://localhost:4200/admin` | Retour dans l'espace utilisateur |

**À dire :** « Le seuil de PM2.5 est 50. Pour un adulte sain, 20 / 50 = 0,4 : bon. Pour un asthmatique, le seuil baisse à 30, donc 20 / 30 = 0,67 : moyen. C'est le pattern **Strategy**. »

Retour chez `ahmed`, recharge la page : l'onglet **Statistiques anonymes** compte 1 asthmatique.

> Avant Postman, **supprime le profil d'amine** (bouton **Supprimer** sur sa page). La collection en crée un nouveau.

## 8. Démo asynchrone

### A. Air & Santé envoie

1. `http://localhost:15672` → **Queues** → `airQualityQueue`. Note le nombre **Ready**.
2. Chez `ahmed`, refais **Importer Open-Meteo** sur une zone.
3. Le nombre augmente de un par relevé créé.
4. Pour lire un message : section **Get messages**, *Ack Mode* = **Nack message requeue true**, puis **Get Message(s)**.

**À dire :** « Personne ne consomme encore cette file, donc les messages attendent. C'est normal : ils sont destinés au microservice d'un collègue. »

### B. Air & Santé reçoit

1. **Queues** → `measurementQueue` → **Publish message**.
2. *Payload* : `Nouvelle mesure : Tunis PM2.5 = 14` → **Publish message**.
3. La console de **l'une** des deux instances affiche :

```text
===========================
 NOUVELLE MESURE
===========================
Nouvelle mesure : Tunis PM2.5 = 14
===========================
```

Même chose avec `forecastQueue` : la console affiche `NOUVELLE PREVISION`.

### C. La preuve que c'est asynchrone

1. **Arrête les deux instances** d'Air & Santé.
2. Publie un message dans `measurementQueue` : **Ready** passe à 1.
3. Redémarre Air & Santé.
4. Le message s'affiche dans la console et **Ready** revient à 0.

**À dire :** « Le destinataire était éteint et rien n'a été perdu. Avec un appel synchrone, on aurait eu une erreur. »

Attends ensuite 90 secondes avant de continuer.

## 9. Démo synchrone et panne

| # | Faire | Voir |
|---|---|---|
| 1 | Chez `amine`, ouvrir les **Détails** d'une zone | Le vent s'affiche |
| 2 | Console d'Air & Santé | `[PrevisionClient#findAll] ---> GET http://PREVISION/api/forecasts` |
| 3 | **Arrêter Prévisions**, puis recharger la page | Un bandeau d'erreur, « Prévision indisponible. », et **le reste de la page fonctionne** |
| 4 | Redémarrer Prévisions, attendre 90 secondes, recharger | Le vent revient |

**À dire :** « L'adresse est `http://PREVISION`, pas `localhost:8083` : c'est Eureka qui la traduit. Et une panne chez Mehdi ne fait pas tomber mon service. »

Si le vent affiché a une date passée, c'est normal : il y a peu de prévisions en base, et le service prend la plus proche de maintenant.

## 10. Postman : droits, DTO, relations, Observer

Lance d'abord les trois requêtes du dossier **0 - Tokens** : ahmed, amine et le Gateway lui-même (Client Credentials). Un token dure **5 minutes** : si tout répond 401, relance ce dossier.

Chaque nom de requête contient le **code attendu**. Suis l'ordre des dossiers, car les identifiants passent de l'un à l'autre.

| Dossier | Ce qu'il montre | À dire |
|---|---|---|
| 1 - Visiteur et droits | Visiteur : 401 partout. User : 403 en écriture. Prévisions : 401 sans token, 200 avec celui du Gateway (atelier) | « 401 : qui es-tu ? 403 : tu n'as pas le droit. » |
| 2 - CRUD zone | 201, 200, recherche par nom et par type, 404 | « Un identifiant inconnu donne un 404 propre. » |
| 3 - DTO et validation | 400 avec **un message par champ** | « Le DTO est contrôlé avant d'atteindre le service. » |
| 4 - Relations | Affecter, deuxième essai refusé (400), désaffecter | « ManyToMany entre source et polluant. » |
| 5 - Synchrone et API externe | Vent, puis import Open-Meteo | « Feign vers un collègue, Feign vers Internet. » |
| 6 - Asynchrone, indice et Observer | 60 → `MOYEN`, puis 180 → `TRES_MAUVAIS` | voir ci-dessous |
| 7 - Recherche, pagination, statistiques | Période, page de 3, moyennes, top des zones | « Query Methods et JPQL. » |
| 8 - Profil santé | Conseils personnalisés, 403 sur le profil d'un autre | « L'identifiant est comparé à celui du token. » |
| 9 - Schedulers | Voir la partie 11 | |
| 10 - Nettoyage | 204 | À lancer **après** la partie 11 |

**L'Observer (dossier 6).** Le seuil est 100. Au deuxième relevé, la console affiche :

```text
[EMAIL] Seuil depasse dans la zone Zone Postman modifiee : NO2 = 180.0 µg/m3 (seuil 100.0)
[SMS] Seuil depasse dans la zone Zone Postman modifiee : NO2 = 180.0 µg/m3 (seuil 100.0)
```

Le premier relevé (60) n'avait rien déclenché : on prévient seulement quand la situation **change**. L'envoi est simulé dans la console.

## 11. Schedulers

Ils tournent seuls à 1 h et à 7 h. Pour la démo, on les lance à la main : dans Angular, chez `ahmed`, **Air & santé** → **Tâches planifiées**, ou dans Postman **avant le dossier 10**.

### Dépassements de seuil

Clique sur **Lancer maintenant**. La page affiche le nombre de dépassements, et la console de **l'une** des deux instances le détail :

```text
[ALERTE POLLUTION] Zone Zone Postman modifiee - NO2 = 180.0 µg/m3 - seuil 100.0
[SCHEDULER] 1 depassement(s) detecte(s) sur 24h
```

### Indices manquants

Un relevé créé par l'application a toujours un indice. Pour voir le scheduler travailler, on insère donc un relevé **sans indice** directement en base (pgAdmin, base `air_et_sante_db`) :

```sql
INSERT INTO air_readings (concentration, date_mesure, source, indice, air_zone_id_zone, pollutant_id_pollutant)
SELECT 30, now(), 'CAPTEUR', NULL,
       (SELECT min(id_zone) FROM air_zones),
       (SELECT id_pollutant FROM pollutants WHERE symbole = 'PM2.5');
```

1. Dans **Tâches planifiées**, lance **Indices manquants** : « 1 indice(s) manquant(s) calculé(s). »
2. La console affiche `[SCHEDULER] 1 indice(s) complete(s)`.
3. Dans Angular, le relevé a maintenant l'indice **Moyen** (30 / 50 = 0,6).
4. Supprime ensuite ce relevé dans Angular, pour garder des données propres.

**À dire :** « Ces adresses n'existent qu'avec le profil `dev` et sont réservées à l'admin. En vrai, personne ne clique : `@Scheduled` les lance chaque nuit. »

## 12. Deux instances, Actuator, Swagger

**Load balancing.** Recharge plusieurs fois une page de zone : les logs arrivent tantôt dans la console de 8086, tantôt dans celle de 8096. Arrête 8096 : l'application continue. Pendant quelques secondes, une requête peut encore viser l'instance arrêtée.

**Actuator**

| Adresse | Montre |
|---|---|
| `http://localhost:8086/api/actuator/health` | L'état du service et de la base |
| `http://localhost:8086/api/actuator/info` | Nom, version, équipe |
| `http://localhost:8086/api/actuator/metrics` | La liste des mesures disponibles |
| `http://localhost:8086/api/actuator/loggers` | Les niveaux de logs |

**Swagger.** `http://localhost:8080/swagger-ui.html` présente toutes les adresses et les DTO. Les essais répondent 401, car l'interface n'envoie pas de token : on les teste avec Postman.

## 13. En cas de problème

| Symptôme | Cause probable | Solution |
|---|---|---|
| 503 juste après le démarrage | Annuaire Eureka pas encore reçu | Attendre 90 secondes |
| 401 partout dans Postman | Token expiré | Relancer **0 - Tokens** |
| 401 partout dans Angular | Session expirée ou Keycloak arrêté | Vérifier 8180, se reconnecter |
| « Le Gateway (port 8080) ne répond pas. » | Gateway arrêté | Le démarrer |
| Prévisions ne démarre pas : mot de passe refusé | Variable manquante | Ajouter `SPRING_DATASOURCE_PASSWORD` |
| Prévisions ne compile pas | Mauvais JDK | JDK 21 ou plus |
| Erreur en créant un relevé | RabbitMQ arrêté | Démarrer le service Windows RabbitMQ |
| 503 sur l'import Open-Meteo | Pas d'Internet | Vérifier la connexion |
| `Port 8086 was already in use` | Ancienne instance encore ouverte | L'arrêter dans IntelliJ |
| Pas de page d'inscription dans Keycloak | Royaume pas à jour | Lancer `Backend/keycloak/update-realm.bat` |
| « Creer mon profil » échoue dans Postman | amine a déjà un profil | Le supprimer dans Angular |

## 14. Version courte : 10 minutes

| Temps | Montrer |
|---|---|
| 0–1 min | Eureka : tous les services UP, deux instances |
| 1–2 min | Visiteur bloqué, puis inscription dans Keycloak |
| 2–4 min | ahmed : connexion Keycloak, ajouter, chercher, trier |
| 4–5 min | **Importer Open-Meteo**, puis la console et le message RabbitMQ |
| 5–7 min | amine : profil, « Bon » contre « Moyen », vent |
| 7–8 min | Arrêter Prévisions : erreur claire, page toujours utilisable |
| 8–9 min | Publier dans `measurementQueue`, lire la console |
| 9–10 min | Postman : un 400 de DTO et un scheduler |

Prépare avant : une fenêtre normale et une privée, connectées, Postman avec des tokens récents, le relevé PM2.5 corrigé à 20.
