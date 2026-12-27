import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { EntityForm } from './entity-form';

describe('EntityForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [EntityForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(EntityForm);
    fixture.componentRef.setInput('fields', [{ key: 'nom', label: 'Nom', type: 'text' }]);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
