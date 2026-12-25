import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TableConfig } from '../../models/table-config';
import { DataTable } from './data-table';

describe('DataTable', () => {
  const rows = signal([...Array(7).keys()].map((i) => ({ id: i + 1, nom: `Ville ${i + 1}` })));
  const config: TableConfig = {
    key: 'villes',
    title: 'Villes',
    idKey: 'id',
    columns: [{ key: 'nom', label: 'Nom' }],
    rows: () => rows(),
    remove: (row) => rows.update((list) => list.filter((r) => r.id !== row['id'])),
  };

  function create(): HTMLElement {
    const fixture = TestBed.createComponent(DataTable);
    fixture.componentRef.setInput('config', config);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    element.addEventListener('click', () => fixture.detectChanges());
    element.addEventListener('input', () => fixture.detectChanges());
    return element;
  }

  const lines = (element: HTMLElement) => element.querySelectorAll('tbody tr').length;
  const button = (element: HTMLElement, text: string) =>
    [...element.querySelectorAll('button')].find((b) => b.textContent?.trim() === text)!;

  it('pagine et recherche', () => {
    const element = create();
    expect(lines(element)).toBe(5);
    button(element, 'Suivant').click();
    expect(lines(element)).toBe(2);

    const search = element.querySelector('input')!;
    search.value = 'ville 3';
    search.dispatchEvent(new Event('input', { bubbles: true }));
    expect(lines(element)).toBe(1);
  });

  it('supprime seulement après confirmation et sans bouton interdit', () => {
    const element = create();
    expect(button(element, '+ Ajouter')).toBeUndefined();
    button(element, 'Supprimer').click();
    expect(rows().length).toBe(7);
    element.querySelector<HTMLButtonElement>('app-confirm-dialog .btn-danger')!.click();
    expect(rows().length).toBe(6);
  });
});
