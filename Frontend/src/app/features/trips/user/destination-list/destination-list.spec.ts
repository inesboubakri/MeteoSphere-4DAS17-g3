import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DestinationList } from './destination-list';

describe('DestinationList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [DestinationList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(DestinationList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
