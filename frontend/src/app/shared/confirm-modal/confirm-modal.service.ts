import {
  ApplicationRef,
  ComponentRef,
  EnvironmentInjector,
  Injectable,
  createComponent,
  inject,
} from '@angular/core';
import { ConfirmModalComponent } from './confirm-modal.component';

/** Opciones del dialogo de confirmacion. */
export interface ConfirmarOpciones {
  titulo: string;
  mensaje: string;
  textoConfirmar?: string;
  textoCancelar?: string;
  /** Marca la accion como destructiva (boton de confirmacion en rojo). */
  peligro?: boolean;
}

/**
 * Muestra el modal de confirmacion reutilizable desde cualquier componente:
 *
 *   this.confirm
 *     .confirmar({ titulo: 'Eliminar producto', mensaje: '¿Eliminar...?', peligro: true })
 *     .then((confirmado) => { if (confirmado) { ...eliminar... } });
 *
 * Resuelve true si el usuario confirma y false si cancela. Se encarga de crear,
 * adjuntar y destruir el componente del modal, por lo que no hace falta
 * declararlo en ninguna plantilla.
 */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly appRef = inject(ApplicationRef);
  private readonly environmentInjector = inject(EnvironmentInjector);

  private modal: ComponentRef<ConfirmModalComponent> | null = null;
  private resolver: ((confirmado: boolean) => void) | null = null;

  confirmar(opciones: ConfirmarOpciones): Promise<boolean> {
    // Cancela (con false) cualquier dialogo que siga abierto.
    this.cerrar(false);

    return new Promise<boolean>((resolve) => {
      this.resolver = resolve;

      const modal = createComponent(ConfirmModalComponent, {
        environmentInjector: this.environmentInjector,
      });
      this.modal = modal;
      modal.setInput('titulo', opciones.titulo);
      modal.setInput('mensaje', opciones.mensaje);
      modal.setInput('textoConfirmar', opciones.textoConfirmar ?? 'Confirmar');
      modal.setInput('textoCancelar', opciones.textoCancelar ?? 'Cancelar');
      modal.setInput('peligro', opciones.peligro ?? false);
      modal.instance.respuesta.subscribe((confirmado: boolean) => this.cerrar(confirmado));

      this.appRef.attachView(modal.hostView);
      document.body.appendChild(modal.location.nativeElement);
    });
  }

  /** Resuelve el dialogo pendiente, destruye el modal y limpia el estado. */
  private cerrar(confirmado: boolean): void {
    if (this.resolver) {
      const resolver = this.resolver;
      this.resolver = null;
      resolver(confirmado);
    }
    if (this.modal) {
      const modal = this.modal;
      this.modal = null;
      this.appRef.detachView(modal.hostView);
      (modal.location.nativeElement as HTMLElement).remove();
      modal.destroy();
    }
  }
}
