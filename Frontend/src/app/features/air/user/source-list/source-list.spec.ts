import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { SourceList } from './source-list';

describe('SourceList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [SourceList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(SourceList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
