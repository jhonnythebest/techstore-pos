import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ConfirmModalComponent } from './confirm-modal.component';

describe('ConfirmModalComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({});
  });

  it('muestra el titulo y el mensaje recibidos', () => {
    const fixture = TestBed.createComponent(ConfirmModalComponent);
    fixture.componentRef.setInput('titulo', 'Eliminar producto');
    fixture.componentRef.setInput('mensaje', '¿Eliminar el producto "Laptop Gamer"?');
    fixture.detectChanges();

    const elemento: HTMLElement = fixture.nativeElement;
    expect(elemento.querySelector('h3')?.textContent).toContain('Eliminar producto');
    expect(elemento.textContent).toContain('¿Eliminar el producto "Laptop Gamer"?');
  });

  it('emite true al pulsar Confirmar y false al pulsar Cancelar', () => {
    const fixture = TestBed.createComponent(ConfirmModalComponent);
    const respondio = vi.fn();
    fixture.componentInstance.respuesta.subscribe(respondio);
    fixture.detectChanges();

    const botones: HTMLButtonElement[] = fixture.nativeElement.querySelectorAll('button');
    botones[1]?.click();
    expect(respondio).toHaveBeenLastCalledWith(true);
    botones[0]?.click();
    expect(respondio).toHaveBeenLastCalledWith(false);
  });

  it('el boton de confirmar usa el estilo de peligro cuando la accion es destructiva', () => {
    const fixture = TestBed.createComponent(ConfirmModalComponent);
    fixture.componentRef.setInput('peligro', true);
    fixture.detectChanges();

    const botones: HTMLButtonElement[] = fixture.nativeElement.querySelectorAll('button');
    expect(botones[1]?.classList.contains('btn-peligro')).toBe(true);
    expect(botones[1]?.classList.contains('btn-primario')).toBe(false);
  });
});
