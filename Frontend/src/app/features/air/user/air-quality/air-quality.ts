import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { AirService } from '../../services/air.service';

/** Qualité de l'air pour tous ; profil santé et conseils pour l'utilisateur connecté. */
@Component({
  selector: 'app-air-quality',
  imports: [ConfirmDialog, DatePipe, LabelPipe, MapView, PageHeader, RouterLink, StatusBadge],
  templateUrl: './air-quality.html',
  styleUrl: './air-quality.css',
})
export class AirQuality {
  protected readonly service = inject(AirService);
  protected readonly auth = inject(AuthService);
  protected readonly deleting = signal(false);

  protected readonly zones = computed(() =>
    this.service.zones.all().map((zone) => ({ zone, reading: this.service.latestReading(zone.idZone) })),
  );
  protected readonly markers = computed(() =>
    this.zones().map(({ zone, reading }) => ({
      latitude: zone.latitude, longitude: zone.longitude, label: zone.nom, text: reading ? String(reading.concentration) : '?',
    })),
  );
  protected readonly profile = computed(() => this.service.profiles.all().find((p) => p.userId === this.auth.userId()));
  protected readonly advices = computed(() =>
    this.service.advices.all().filter((a) => a.profil === this.profile()?.profil),
  );

  protected deleteProfile(): void {
    const profile = this.profile();
    if (profile) this.service.profiles.remove(profile.idCache);
    this.deleting.set(false);
  }
}
