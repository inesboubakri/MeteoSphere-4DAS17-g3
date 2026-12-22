import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminDetails } from './admin-details';

describe('AdminDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminDetails);
    fixture.componentRef.setInput('tables', [{ key: 't', title: 'T', idKey: 'id', columns: [{ key: 'nom', label: 'Nom' }], rows: () => [{ id: 1, nom: 'a' }] }]);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
