const RAD = Math.PI / 180;

/** Heure de la journée avec ses minutes : 17 h 30 donne 17,5. */
export function hourOf(date: Date): number {
  return date.getHours() + date.getMinutes() / 60;
}

/** Hauteur du soleil (en degrés), lever et coucher à l'heure locale. Formules simplifiées : à quelques minutes près. */
export function sunAt(date: Date, latitude: number, longitude: number): { elevation: number; sunrise: number; sunset: number } {
  const day = (Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) - Date.UTC(date.getFullYear(), 0, 0)) / 86_400_000;
  const angle = (2 * Math.PI * (day - 81)) / 365;
  const declination = 23.45 * RAD * Math.sin(angle);
  // Écart entre la montre et le soleil : longitude, fuseau horaire et équation du temps
  const shift = longitude / 15 + date.getTimezoneOffset() / 60
    + (9.87 * Math.sin(2 * angle) - 7.53 * Math.cos(angle) - 1.5 * Math.sin(angle)) / 60;
  const base = Math.sin(latitude * RAD) * Math.sin(declination);
  const swing = Math.cos(latitude * RAD) * Math.cos(declination);
  const halfDay = Math.acos(Math.min(1, Math.max(-1, (Math.sin(-0.833 * RAD) - base) / swing))) / RAD / 15;
  return {
    elevation: Math.asin(base + swing * Math.cos((hourOf(date) + shift - 12) * 15 * RAD)) / RAD,
    sunrise: 12 - halfDay - shift,
    sunset: 12 + halfDay - shift,
  };
}

/** 7,52 devient « 7 h 31 ». */
export function hourText(hour: number): string {
  const minutes = Math.round(hour * 60);
  return `${Math.floor(minutes / 60)} h ${String(minutes % 60).padStart(2, '0')}`;
}
