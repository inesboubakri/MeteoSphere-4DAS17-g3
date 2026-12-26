# Architecture du frontend

## Dossiers

```text
src/app/
├── core/            PARTAGÉ : auth (service et guards), modèles User/Role, menus
├── layouts/         PARTAGÉ : public-layout, user-layout, admin-layout
├── shared/          PARTAGÉ : composants, pipes, data/collection, models/table-config
├── pages/           PARTAGÉ : home, login, register, profile, admin-home, user-home, not-found
├── features/        UN DOSSIER PAR MICROSERVICE
│   └── <nom>/
│       ├── models/       interfaces et enums du diagramme de classes
│       ├── services/     <nom>.service.ts (données fictives + CRUD en mémoire)
│       ├── admin/        pages d'administration (liste, détails, formulaire) et <nom>.tables.ts
│       ├── user/         pages utilisateur
│       ├── <nom>.admin.routes.ts
│       ├── <nom>.user.routes.ts
│       └── <nom>.public.routes.ts   (seulement s'il y a des pages publiques)
└── app.routes.ts    PARTAGÉ : déjà branché sur toutes les fonctionnalités
```

## Règles d'équipe

- Une fonctionnalité importe seulement depuis elle-même, `core/` et `shared/`, jamais d'une autre.
- `core/`, `layouts/`, `shared/`, `pages/` et `app.routes.ts` : ne pas les modifier seul.
- Le CSS d'une fonctionnalité reste dans la fonctionnalité. Les couleurs sont définies une seule fois dans `styles.css`.
- Composants standalone, un fichier `.ts`, `.html`, `.css` et `.spec.ts` chacun. Services `providedIn: 'root'` avec des signaux.
- Textes en français ; noms du code comme dans le diagramme de classes.

## Comment fonctionnent les tableaux d'administration

`<nom>.tables.ts` décrit chaque tableau (`TableConfig`). Les composants partagés `admin-list`,
`admin-details`, `admin-form` et `data-table` l'affichent. Un bouton n'apparaît que si la fonction
correspondante existe (`create`, `update`, `remove`) : c'est ainsi que les droits sont respectés.
`children` ajoute les sous-tableaux d'une ligne dépliée.

## Accès

| Adresse | Qui | Contrôle |
|---|---|---|
| pages publiques | tout le monde | aucun |
| `/app/**` | USER, et ADMIN (« Voir comme utilisateur ») | `authGuard`, `roleGuard` |
| `/admin/**` | ADMIN | `authGuard`, `roleGuard` |

Toute la logique d'authentification est dans `core/auth/auth.service.ts` : Angular redirige vers Keycloak pour la connexion et l'inscription, puis reçoit un token.

## À valider avec l'équipe (absent du diagramme de classes)

- `ForecastCorrection` : modèle provisoire (la table `forecast_corrections` n'a pas de classe).
- `Volunteer.valide` : ajouté pour « valider un volontaire ».
- `IngestionError.traite` : ajouté pour « marquer une erreur traitée ».
- Les identifiants de liaison (`idShelter`, `idTrip`, `idReport`…) traduisent les associations.
- `Forecast.visibilite` : ajoutée pour l'accueil utilisateur (valeur réelle d'Open-Meteo).
