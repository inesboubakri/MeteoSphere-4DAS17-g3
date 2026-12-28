import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ReportsService } from '../../features/reports/services/reports.service';
import { Home } from './home';

describe('Home', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Home], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('n’annonce « aucune vigilance » que si le service a répondu', async () => {
    await TestBed.configureTestingModule({ imports: [Home], providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] }).compileComponents();
    const fixture = TestBed.createComponent(Home);
    const http = TestBed.inject(HttpTestingController);
    const zones = () => http.match((request) => request.url.endsWith('vigilance/zones'));
    const tile = () => (fixture.detectChanges(), fixture.nativeElement.querySelector('.vigilance').textContent);

    zones().forEach((request) => request.flush('', { status: 503, statusText: 'En panne' }));
    expect(tile()).not.toContain('Aucune vigilance');

    TestBed.inject(ReportsService).vigilance.load();
    zones().forEach((request) => request.flush({ content: [] }));
    expect(tile()).toContain('Aucune vigilance en cours');
  });
});
