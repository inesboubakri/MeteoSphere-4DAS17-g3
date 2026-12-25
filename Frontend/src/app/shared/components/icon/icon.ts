import { Component, computed, input } from '@angular/core';

const PATHS: Record<string, string> = {
  home: 'M3 11l9-8 9 8M5 10v10h14V10',
  cloud: 'M7 18h10a4 4 0 000-8 6 6 0 00-11.5 1.5A3.5 3.5 0 007 18z',
  wind: 'M3 8h11a3 3 0 10-3-3M3 12h15a3 3 0 11-3 3M3 16h8',
  map: 'M9 4L3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14',
  alert: 'M12 3L2 20h20L12 3zM12 10v4M12 17h.01',
  shelter: 'M4 20V10l8-6 8 6v10H4zM10 20v-5h4v5',
  station: 'M12 12v9M8 21h8M12 12a2 2 0 100-4 2 2 0 000 4zM7 15a7 7 0 010-10M17 5a7 7 0 010 10',
  data: 'M4 6c0-4 16-4 16 0s-16 4-16 0v12c0 4 16 4 16 0V6M4 12c0 4 16 4 16 0',
  user: 'M12 12a4 4 0 100-8 4 4 0 000 8zM4 21c0-7 16-7 16 0',
  search: 'M11 18a7 7 0 100-14 7 7 0 000 14zM16 16l5 5',
  calendar: 'M4 6h16v15H4zM4 10h16M8 3v5M16 3v5',
  message: 'M4 5h16v11H9l-5 4V5zM8 9h8M8 12h5',
  bell: 'M6 16v-5a6 6 0 0112 0v5l2 2H4l2-2zM10 21h4',
  logout: 'M14 4H5v16h9M10 12h11M17 8l4 4-4 4',
  menu: 'M4 7h16M4 12h16M4 17h16',
};

@Component({
  selector: 'app-icon',
  templateUrl: './icon.html',
  styleUrl: './icon.css',
})
export class Icon {
  readonly name = input('cloud');
  protected readonly path = computed(() => PATHS[this.name()] ?? PATHS['cloud']);
}
