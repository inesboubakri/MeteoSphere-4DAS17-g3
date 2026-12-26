import { TestBed } from '@angular/core/testing';
import { Row } from '../../models/table-config';
import { EntityForm } from './entity-form';

describe('EntityForm', () => {
  function create() {
    const fixture = TestBed.createComponent(EntityForm);
    fixture.componentRef.setInput('fields', [
      { key: 'nom', label: 'Nom', type: 'text', required: true, minLength: 3 },
      { key: 'age', label: 'Âge', type: 'number', min: 0, max: 120 },
    ]);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const type = (id: string, value: string) => {
      const input = element.querySelector<HTMLInputElement>(id)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
      fixture.detectChanges();
    };
    const errors = () => [...element.querySelectorAll('.error')].map((e) => e.textContent?.trim());
    return { fixture, element, type, errors };
  }

  it('montre l’erreur dès que le champ est touché, sans cliquer sur un bouton', () => {
    const { fixture, element, type, errors } = create();
    expect(errors()).toEqual([]);
    element.querySelector('#f-nom')!.dispatchEvent(new Event('focusin', { bubbles: true }));
    fixture.detectChanges();
    expect(errors()).toEqual(['Ce champ est obligatoire.']);
    expect(element.querySelector('.field')!.classList).toContain('invalid');
    type('#f-nom', 'ab');
    expect(errors()).toEqual(['Au moins 3 caractères.']);
    type('#f-nom', 'abc');
    expect(errors()).toEqual([]);
    expect(element.querySelector('.field')!.classList).toContain('valid');
  });

  it('n’envoie rien si un champ est faux, puis envoie le texte sans espaces inutiles', () => {
    const { fixture, element, type, errors } = create();
    const sent: Row[] = [];
    fixture.componentInstance.saved.subscribe((value) => sent.push(value));
    const submit = () => {
      element.querySelector('form')!.dispatchEvent(new Event('submit'));
      fixture.detectChanges();
    };
    type('#f-nom', '  Tunis ');
    type('#f-age', '200');
    submit();
    expect(sent).toEqual([]);
    expect(errors()).toEqual(['La valeur maximale est 120.']);
    type('#f-age', '20');
    submit();
    expect(sent).toEqual([{ nom: 'Tunis', age: 20 }]);
  });

  it('montre le refus du backend sous le bon champ jusqu’à la correction', () => {
    const { fixture, type, errors } = create();
    type('#f-nom', 'Tunis');
    fixture.componentRef.setInput('errors', { nom: 'Ce nom existe déjà', '': 'Autre problème' });
    fixture.detectChanges();
    expect(errors()).toEqual(['Ce nom existe déjà', 'Autre problème']);
    type('#f-nom', 'Sfax');
    expect(errors()).toEqual([]);
  });
});
