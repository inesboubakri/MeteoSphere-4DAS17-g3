import { Component, computed, inject } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { ReportsService } from '../../services/reports.service';

@Component({
  selector: 'app-vigilance-map',
  imports: [LabelPipe, MapView, PageHeader, StatusBadge],
  templateUrl: './vigilance-map.html',
  styleUrl: './vigilance-map.css',
})
export class VigilanceMap {
  protected readonly service = inject(ReportsService);
  protected readonly markers = computed(() =>
    this.service.vigilance.all().map((zone) => {
      const [latitude, longitude] = this.service.zonePosition(zone.zoneId);
      return { latitude, longitude, label: `${zone.zoneId} : ${zone.cause}`, text: zone.niveau };
    }),
  );
  protected bulletinsOf(idVigilance: number) {
    return this.service.bulletins.all().filter((b) => b.idVigilance === idVigilance);
  }
}
