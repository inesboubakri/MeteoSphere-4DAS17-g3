import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Modal } from './modal';

describe('Modal', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Modal], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Modal);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('laisse le curseur entrer dans les champs, et se ferme par un clic sur le fond', () => {
    const fixture = TestBed.createComponent(Modal);
    let closed = 0;
    fixture.componentInstance.closed.subscribe(() => closed++);
    fixture.detectChanges();
    const press = (selector: string) => {
      const event = new MouseEvent('mousedown', { bubbles: true, cancelable: true });
      fixture.nativeElement.querySelector(selector).dispatchEvent(event);
      return event.defaultPrevented;
    };
    expect(press('.body')).toBe(false);
    expect(closed).toBe(0);
    press('dialog');
    expect(closed).toBe(1);
  });
});
