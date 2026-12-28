/** Toutes les entrées de menu, pour tous les rôles. */
export interface MenuItem {
  label: string;
  path: string;
  icon: string;
}

export const PUBLIC_MENU: MenuItem[] = [
  { label: 'Accueil', path: '/', icon: 'home' },
  { label: 'Prévisions', path: '/previsions', icon: 'cloud' },
  { label: 'Qualité de l’air', path: '/qualite-air', icon: 'wind' },
  { label: 'Destinations', path: '/destinations', icon: 'map' },
  { label: 'Vigilance', path: '/vigilance', icon: 'alert' },
  { label: 'Refuges', path: '/refuges', icon: 'shelter' },
  { label: 'Stations', path: '/stations', icon: 'station' },
];

export const USER_MENU: MenuItem[] = [
  { label: 'Accueil', path: '/app', icon: 'home' },
  { label: 'Prévisions', path: '/app/previsions', icon: 'cloud' },
  { label: 'Air & santé', path: '/app/air', icon: 'wind' },
  { label: 'Mes voyages', path: '/app/voyages', icon: 'map' },
  { label: 'Mes signalements', path: '/app/signalements', icon: 'alert' },
  { label: 'Refuges & entraide', path: '/app/refuges', icon: 'shelter' },
  { label: 'Stations', path: '/app/stations', icon: 'station' },
  { label: 'Observations', path: '/app/observations', icon: 'data' },
  { label: 'Mon profil', path: '/app/profil', icon: 'user' },
];

export const ADMIN_MENU: MenuItem[] = [
  { label: 'Tableau de bord', path: '/admin', icon: 'home' },
  { label: 'Refuges & entraide', path: '/admin/refuges', icon: 'shelter' },
  { label: 'Ingestion', path: '/admin/ingestion', icon: 'data' },
  { label: 'Prévisions', path: '/admin/previsions', icon: 'cloud' },
  { label: 'Stations & IoT', path: '/admin/stations', icon: 'station' },
  { label: 'Signalements', path: '/admin/signalements', icon: 'alert' },
  { label: 'Air & santé', path: '/admin/air', icon: 'wind' },
  { label: 'Voyages', path: '/admin/voyages', icon: 'map' },
  { label: 'Mon profil', path: '/admin/profil', icon: 'user' },
];
