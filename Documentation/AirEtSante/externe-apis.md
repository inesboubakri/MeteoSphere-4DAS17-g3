# APIs externes : idées de fonctionnalités avancées

Ce document propose des APIs à ajouter à Air & Santé, de la plus utile à la plus optionnelle. **Rien de tout cela n'est encore codé**, sauf Open-Meteo.

> Ces fonctionnalités ne viennent pas des ateliers. Fais valider ton choix par le professeur avant de coder.

## Sommaire

1. [Ma recommandation](#1-ma-recommandation)
2. [Ce qui existe déjà](#2-ce-qui-existe-déjà)
3. [Email d'alerte : Brevo](#3-email-dalerte--brevo)
4. [Assistant santé : Gemini](#4-assistant-santé--gemini)
5. [UV, poussière et pollen : Open-Meteo](#5-uv-poussière-et-pollen--open-meteo)
6. [Trouver une ville : géocodage](#6-trouver-une-ville--géocodage)
7. [Autres idées](#7-autres-idées)
8. [Règles pour toutes les APIs](#8-règles-pour-toutes-les-apis)
9. [Ordre de travail](#9-ordre-de-travail)

---

## 1. Ma recommandation

| Priorité | Fonctionnalité | API | Clé ? | Effort | Pourquoi |
|:---:|---|---|:---:|:---:|---|
| 1 | Vrai email d'alerte | Brevo | oui | moyen | L'Observer existe déjà, il ne reste qu'à envoyer |
| 2 | Conseil rédigé par une IA | Gemini | oui | moyen | Très visible pendant la démo |
| 3 | UV, poussière, pollen | Open-Meteo | non | faible | Même API qu'aujourd'hui |
| 4 | Coordonnées d'une ville automatiques | Open-Meteo Geocoding | non | faible | Pratique pour l'admin |

**Si tu n'en choisis que deux : Brevo et Gemini.** La première prouve que l'architecture est extensible, la deuxième impressionne.

Vérifié le 24/12/2026 : les APIs Open-Meteo citées ici ont répondu pour la Tunisie. Pour Brevo et Gemini, les offres ont été vérifiées sur le Web, mais les exemples de code n'ont **pas été exécutés**, car il faut une clé.

## 2. Ce qui existe déjà

`OpenMeteoClient` importe PM10, PM2.5, CO, NO2, SO2 et O3 dans les relevés. C'est le modèle à suivre pour toutes les autres :

```text
Controller → Service → @FeignClient(url = "...") → API externe
```

Open-Meteo est gratuit et sans clé pour un usage non commercial, y compris éducatif, avec moins de 10 000 appels par jour.

## 3. Email d'alerte : Brevo

**L'idée.** Quand un seuil est dépassé, une vraie personne reçoit un vrai email. Aujourd'hui, `EmailNotificationObserver` écrit seulement `[EMAIL] Seuil depasse…` dans la console.

**L'offre gratuite.** 300 emails par jour, avec une mention « Sent with Brevo » dans l'email.

**Préparation.** Créer un compte, valider l'adresse d'expéditeur, créer une clé API.

```java
@FeignClient(name = "BREVO", url = "https://api.brevo.com")
public interface BrevoClient {
    @PostMapping("/v3/smtp/email")
    void envoyer(@RequestHeader("api-key") String cle, @RequestBody EmailRequest email);
}
```

```json
{
  "sender": { "name": "MeteoSphere", "email": "adresse-validee@exemple.com" },
  "to": [ { "email": "destinataire@exemple.com" } ],
  "subject": "Alerte pollution : Tunis centre",
  "htmlContent": "<p>PM2.5 = 80 µg/m3, seuil 50.</p>"
}
```

**Où le mettre.** Dans `EmailNotificationObserver.onSeuilDepasse()`. `AirReadingServiceImpl` ne change pas : c'est exactement l'intérêt du pattern **Observer**.

**Les pièges**

- **À qui écrire ?** Ma base connaît seulement le `userId`, l'email est dans Keycloak. Commence avec une adresse fixe dans la configuration.
- **Si Brevo est en panne**, la création du relevé ne doit pas échouer : entoure l'envoi d'un `try/catch` et écris l'erreur dans les logs.
- **Le quota** : l'Observer prévient seulement quand la situation change, ce qui limite déjà le nombre d'emails.

**Alternative sans API HTTP** : `spring-boot-starter-mail` avec un serveur SMTP. C'est plus classique, mais ce n'est pas un appel d'API REST.

**Démo.** Postman, relevé à 180 → l'email arrive sur le téléphone.

## 4. Assistant santé : Gemini

**L'idée.** Un bouton **Expliquer** dans les détails d'une zone. L'IA transforme les chiffres en deux phrases simples :

> « L'air de Tunis est correct, mais vous êtes asthmatique : évitez de courir cet après-midi. »

**L'offre gratuite.** Le modèle `gemini-3.8-flash` a un palier gratuit et la Tunisie fait partie des pays disponibles. Les limites changent : regarde celles de ton projet dans Google AI Studio.

**Préparation.** Créer une clé sur `https://aistudio.google.com`.

```java
@FeignClient(name = "GEMINI", url = "https://generativelanguage.googleapis.com")
public interface GeminiClient {
    @PostMapping("/v1beta/models/gemini-3.8-flash:generateContent")
    GeminiResponse generer(@RequestHeader("x-goog-api-key") String cle,
                           @RequestBody GeminiRequest requete);
}
```

Le corps envoyé :

```json
{ "contents": [ { "parts": [ { "text": "la consigne et les données" } ] } ] }
```

La réponse se lit dans `candidates[0].content.parts[0].text`.

**Exemple de consigne**

```text
Tu es un assistant de prévention. Réponds en français, en deux phrases simples.
N'invente aucun chiffre et ne donne aucun diagnostic médical.
Zone : Tunis centre. Profil : ASTHMATIQUE.
PM2.5 = 20 µg/m3 (indice MOYEN). O3 = 69 µg/m3 (indice BON).
```

**Où le mettre.** `GET /api/health-advices/personnalises/resume?userId=&zoneId=`. Le service réutilise les conseils personnalisés déjà calculés et les donne à l'IA.

**Les pièges**

- **L'indice reste calculé par mon code** (Strategy). L'IA ne fait que rédiger : elle peut se tromper, un calcul non.
- **Vie privée** : une donnée de santé est sensible. N'envoie ni `userId`, ni nom, ni email. Avec le palier gratuit, Google peut utiliser les textes envoyés pour améliorer ses produits.
- **Si Gemini ne répond pas**, affiche les conseils de la base.
- **Affiche** « Texte généré par IA, ne remplace pas un avis médical ».

**Démo.** Même zone, profil asthmatique puis sportif : deux textes différents.

## 5. UV, poussière et pollen : Open-Meteo

**L'idée.** Compléter la page d'une zone avec l'indice UV, la poussière du désert, utile dans le sud, et le pollen d'olivier, utile aux allergiques.

Même adresse qu'aujourd'hui, avec d'autres paramètres :

```text
https://air-quality-api.open-meteo.com/v1/air-quality
  ?latitude=36.8&longitude=10.18
  &current=european_aqi,uv_index,dust,olive_pollen,grass_pollen
  &timezone=auto
```

Réponse obtenue pour Tunis le 24/12/2026 :

```json
{ "european_aqi": 25, "uv_index": 0.60, "dust": 0.0, "olive_pollen": 0.0, "grass_pollen": 0.0 }
```

**Aller plus loin.** Avec `hourly=pm2_5&forecast_days=2`, on obtient les valeurs heure par heure. On peut alors répondre à : **« À quelle heure sortir courir demain ? »**

**Les pièges**

- Le pollen vient du modèle européen et n'existe qu'en saison. Zéro en décembre est normal ; vérifie aussi les zones du sud, qui peuvent ne pas être couvertes.
- Ce sont des **modèles**, pas des capteurs installés sur place.

## 6. Trouver une ville : géocodage

**L'idée.** L'admin tape « Bizerte » et la latitude et la longitude se remplissent toutes seules.

```text
https://geocoding-api.open-meteo.com/v1/search?name=Bizerte&count=1&language=fr
```

Réponse obtenue, raccourcie :

```json
{ "results": [ { "name": "Bizerte", "latitude": 37.27442, "longitude": 9.87391, "country": "Tunisie" } ] }
```

**Où le mettre.** `GET /api/air-zones/coordonnees?ville=Bizerte`, puis un bouton dans le formulaire Angular.

**Le piège.** Plusieurs villes du monde portent le même nom : demande plusieurs résultats et garde ceux dont le pays est la Tunisie. Si la ville est inconnue, il n'y a pas de `results`.

## 7. Autres idées

| Idée | API | Intérêt | Attention |
|---|---|---|---|
| Alerte sur le téléphone | Telegram Bot | Gratuit, effet immédiat ; un nouvel Observer | L'utilisateur doit d'abord écrire au bot |
| Comparer avec une vraie station | WAQI (`aqicn.org`) | Modèle contre capteur réel | Token gratuit, usage non commercial ; la station peut être loin |
| Graphique dans l'email | QuickChart | Une image à partir d'une simple URL | Service tiers : n'y mets pas de données personnelles |

**À éviter**

- **SMS réels** : souvent payants, et les comptes d'essai sont limités.
- **Vent depuis Open-Meteo** : techniquement facile, mais c'est le rôle de Prévisions. Le prendre ailleurs enlèverait l'intérêt de l'appel synchrone.

## 8. Règles pour toutes les APIs

1. **Jamais de clé dans Git.** Une clé publiée est une clé volée.

   ```properties
   # application.properties
   gemini.api.key=${GEMINI_API_KEY}
   ```

   La valeur se met dans *Environment variables* d'IntelliJ.
2. **Jamais de clé dans Angular** : tout le monde peut lire le code du navigateur. L'appel part toujours du backend.
3. **Prévoir la panne** : l'application doit continuer sans l'API. `GlobalExceptionHandler` transforme déjà une `FeignException` en 503.
4. **Fixer un délai maximum** pour ne pas bloquer l'utilisateur.
5. **Ne pas appeler à chaque affichage** : garde le résultat en base, comme les relevés importés.
6. **Des DTO dédiés**, jamais la réponse brute de l'API vers Angular.
7. **Deux instances = deux schedulers.** Si un scheduler envoie des emails, chacun sera envoyé deux fois. Pour une démo, lance une seule instance.

## 9. Ordre de travail

Une API à la fois, dans cet ordre :

1. Tester l'API dans **Postman**, sans écrire de code.
2. Créer les DTO à partir du JSON reçu.
3. Créer le `@FeignClient`.
4. Ajouter la méthode dans le service, avec le cas de panne.
5. Ajouter l'adresse dans le controller, avec les droits. Un nouveau préfixe `/api/...` doit aussi être ajouté dans les routes du Gateway.
6. Tester dans Postman avec un token.
7. Ajouter le bouton dans Angular.
8. Ajouter l'étape dans [test.md](test.md).

## Sources

- [Open-Meteo, qualité de l'air](https://open-meteo.com/en/docs/air-quality-api) et [conditions d'utilisation](https://open-meteo.com/en/terms)
- [Brevo, API email](https://www.brevo.com/features/email-api/) et [limites du plan gratuit](https://help.brevo.com/hc/en-us/articles/208580669)
- [Gemini, tarifs](https://ai.google.dev/gemini-api/docs/pricing), [limites](https://ai.google.dev/gemini-api/docs/rate-limits) et [pays disponibles](https://ai.google.dev/gemini-api/docs/available-regions)
- [WAQI, documentation](https://aqicn.org/api/)
- [Telegram, Bot API](https://core.telegram.org/bots/api)
