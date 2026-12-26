import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { roleGuard } from './core/auth/role.guard';
import { Role } from './core/models/role';
import { AdminLayout } from './layouts/admin-layout/admin-layout';
import { PublicLayout } from './layouts/public-layout/public-layout';
import { UserLayout } from './layouts/user-layout/user-layout';
import { NotFound } from './pages/not-found/not-found';

/** Chaque fonctionnalité charge ses propres fichiers de routes. */
export const routes: Routes = [
  {
    path: 'app',
    component: UserLayout,
    canActivate: [authGuard, roleGuard],
    data: { roles: [Role.USER, Role.ADMIN] },
    children: [
      { path: '', loadComponent: () => import('./pages/user-home/user-home').then((m) => m.UserHome) },
      { path: 'profil', loadComponent: () => import('./pages/profile/profile').then((m) => m.Profile) },
      { path: 'refuges', loadChildren: () => import('./features/refuges/refuges.user.routes').then((m) => m.REFUGES_USER_ROUTES) },
      { path: 'observations', loadChildren: () => import('./features/ingestion/ingestion.user.routes').then((m) => m.INGESTION_USER_ROUTES) },
      { path: 'previsions', loadChildren: () => import('./features/forecasts/forecasts.user.routes').then((m) => m.FORECASTS_USER_ROUTES) },
      { path: 'stations', loadChildren: () => import('./features/stations/stations.user.routes').then((m) => m.STATIONS_USER_ROUTES) },
      { path: 'signalements', loadChildren: () => import('./features/reports/reports.user.routes').then((m) => m.REPORTS_USER_ROUTES) },
      { path: 'air', loadChildren: () => import('./features/air/air.user.routes').then((m) => m.AIR_USER_ROUTES) },
      { path: 'voyages', loadChildren: () => import('./features/trips/trips.user.routes').then((m) => m.TRIPS_USER_ROUTES) },
    ],
  },
  {
    path: 'admin',
    component: AdminLayout,
    canActivate: [authGuard, roleGuard],
    data: { roles: [Role.ADMIN] },
    children: [
      { path: '', loadComponent: () => import('./pages/admin-home/admin-home').then((m) => m.AdminHome) },
      { path: 'profil', loadComponent: () => import('./pages/profile/profile').then((m) => m.Profile) },
      { path: 'refuges', loadChildren: () => import('./features/refuges/refuges.admin.routes').then((m) => m.REFUGES_ADMIN_ROUTES) },
      { path: 'ingestion', loadChildren: () => import('./features/ingestion/ingestion.admin.routes').then((m) => m.INGESTION_ADMIN_ROUTES) },
      { path: 'previsions', loadChildren: () => import('./features/forecasts/forecasts.admin.routes').then((m) => m.FORECASTS_ADMIN_ROUTES) },
      { path: 'stations', loadChildren: () => import('./features/stations/stations.admin.routes').then((m) => m.STATIONS_ADMIN_ROUTES) },
      { path: 'signalements', loadChildren: () => import('./features/reports/reports.admin.routes').then((m) => m.REPORTS_ADMIN_ROUTES) },
      { path: 'air', loadChildren: () => import('./features/air/air.admin.routes').then((m) => m.AIR_ADMIN_ROUTES) },
      { path: 'voyages', loadChildren: () => import('./features/trips/trips.admin.routes').then((m) => m.TRIPS_ADMIN_ROUTES) },
    ],
  },
  {
    path: '',
    component: PublicLayout,
    children: [
      { path: '', loadComponent: () => import('./pages/home/home').then((m) => m.Home) },
      { path: 'connexion', loadComponent: () => import('./pages/login/login').then((m) => m.Login) },
      { path: 'inscription', loadComponent: () => import('./pages/register/register').then((m) => m.Register) },
      { path: 'refuges', loadChildren: () => import('./features/refuges/refuges.public.routes').then((m) => m.REFUGES_PUBLIC_ROUTES) },
      { path: 'previsions', loadChildren: () => import('./features/forecasts/forecasts.public.routes').then((m) => m.FORECASTS_PUBLIC_ROUTES) },
      { path: 'stations', loadChildren: () => import('./features/stations/stations.public.routes').then((m) => m.STATIONS_PUBLIC_ROUTES) },
      { path: 'vigilance', loadChildren: () => import('./features/reports/reports.public.routes').then((m) => m.REPORTS_PUBLIC_ROUTES) },
      { path: 'qualite-air', loadChildren: () => import('./features/air/air.public.routes').then((m) => m.AIR_PUBLIC_ROUTES) },
      { path: 'destinations', loadChildren: () => import('./features/trips/trips.public.routes').then((m) => m.TRIPS_PUBLIC_ROUTES) },
      { path: 'desabonnement', loadComponent: () => import('./pages/unsubscribe/unsubscribe').then((m) => m.Unsubscribe) },
      { path: '**', component: NotFound },
    ],
  },
];
