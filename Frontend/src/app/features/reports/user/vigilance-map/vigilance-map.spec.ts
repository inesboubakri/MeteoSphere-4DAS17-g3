import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { VigilanceMap } from './vigilance-map';

describe('VigilanceMap', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [VigilanceMap], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(VigilanceMap);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
