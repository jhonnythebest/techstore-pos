import {
  ApplicationRef,
  ComponentRef,
  EnvironmentInjector,
  Injectable,
  createComponent,
  inject,
} from '@angular/core';
import { Cliente } from '../../core/models';
import { ClienteRapidoModalComponent } from './cliente-rapido-modal.component';

/**
 * Abre el modal de alta rapida de cliente desde cualquier pantalla (el POS lo
 * usa al momento de cobrar): crea, adjunta y destruye el componente, y resuelve
 * con el Cliente creado o null si el usuario cancelo.
 *
 *   const cliente = await this.clienteRapido.abrir();
 *   if (cliente) { ...seleccionarlo en la venta... }
 */
@Injectable({ providedIn: 'root' })
export class ClienteRapidoService {
  private readonly appRef = inject(ApplicationRef);
  private readonly environmentInjector = inject(EnvironmentInjector);

  private modal: ComponentRef<ClienteRapidoModalComponent> | null = null;
  private resolver: ((cliente: Cliente | null) => void) | null = null;

  abrir(): Promise<Cliente | null> {
    this.cerrar(null);

    return new Promise<Cliente | null>((resolve) => {
      this.resolver = resolve;

      const modal = createComponent(ClienteRapidoModalComponent, {
        environmentInjector: this.environmentInjector,
      });
      this.modal = modal;
      modal.instance.resultado.subscribe((cliente: Cliente | null) => this.cerrar(cliente));

      this.appRef.attachView(modal.hostView);
      document.body.appendChild(modal.location.nativeElement);
    });
  }

  private cerrar(cliente: Cliente | null): void {
    if (this.resolver) {
      const resolver = this.resolver;
      this.resolver = null;
      resolver(cliente);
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
