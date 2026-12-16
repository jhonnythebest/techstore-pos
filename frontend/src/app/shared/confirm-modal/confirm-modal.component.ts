import { Component, input, output } from '@angular/core';

/**
 * Modal de confirmacion reutilizable que reemplaza los dialogos nativos del
 * navegador. Emite `true` cuando el usuario confirma la accion y `false`
 * cuando la cancela ( boton Cancelar, clic en el fondo o tecla Escape ).
 */
@Component({
  selector: 'app-confirm-modal',
  template: `
    <div class="modal-fondo" (click)="cancelar()">
      <div
        class="modal-card modal-confirmar"
        role="dialog"
        aria-modal="true"
        (click)="$event.stopPropagation()"
      >
        <h3>{{ titulo() }}</h3>
        <p class="confirm-mensaje">{{ mensaje() }}</p>
        <div class="acciones">
          <button class="btn btn-secundario" type="button" (click)="cancelar()">
            {{ textoCancelar() }}
          </button>
          <button
            class="btn"
            type="button"
            [class.btn-peligro]="peligro()"
            [class.btn-primario]="!peligro()"
            (click)="aceptar()"
          >
            {{ textoConfirmar() }}
          </button>
        </div>
      </div>
    </div>
  `,
  styles: `
    .modal-confirmar {
      max-width: 420px;
    }
    .confirm-mensaje {
      color: var(--gris);
      margin: 0.8rem 0 0;
      line-height: 1.55;
      font-size: 0.95rem;
    }
    .acciones {
      justify-content: flex-end;
    }
  `,
  host: {
    '(document:keydown.escape)': 'cancelar()',
  },
})
export class ConfirmModalComponent {
  readonly titulo = input('Confirmar accion');
  readonly mensaje = input('');
  readonly textoConfirmar = input('Confirmar');
  readonly textoCancelar = input('Cancelar');
  /** Marca la accion como destructiva (boton de confirmacion en rojo). */
  readonly peligro = input(false);

  readonly respuesta = output<boolean>();

  aceptar(): void {
    this.respuesta.emit(true);
  }

  cancelar(): void {
    this.respuesta.emit(false);
  }
}
