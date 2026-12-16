import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { mensajeError } from '../../core/api-error';
import { ClienteService } from '../../core/cliente.service';
import { Cliente } from '../../core/models';

/**
 * Modal de alta rapida de cliente desde el POS (S: flujo completo de cliente
 * en venta). Busca el DNI en RENIEC para autocompletar el nombre, crea el
 * cliente y lo devuelve para dejarlo seleccionado en la venta.
 */
@Component({
  selector: 'app-cliente-rapido-modal',
  imports: [FormsModule],
  template: `
    <!-- El click en el fondo cierra solo con puntero; el teclado usa Esc o el boton Cancelar. -->
    <!-- eslint-disable-next-line @angular-eslint/template/click-events-have-key-events, @angular-eslint/template/interactive-supports-focus -->
    <div class="modal-fondo" (click)="cancelar()">
      <div
        class="modal-card modal-cliente-rapido"
        role="dialog"
        aria-modal="true"
        aria-label="Registrar cliente rapido"
        tabindex="-1"
        (click)="$event.stopPropagation()"
        (keydown.escape)="cancelar()"
      >
        <h3>Nuevo cliente</h3>
        <p class="cliente-rapido-sub">
          Ingresa el DNI y busca sus datos en RENIEC para no tipear el nombre.
        </p>

        @if (error()) {
          <div class="alerta alerta-error">{{ error() }}</div>
        }
        @if (aviso()) {
          <div class="alerta alerta-ok">{{ aviso() }}</div>
        }

        <label for="rapidoDni">DNI (8 dígitos)</label>
        <div class="dni-linea">
          <input
            id="rapidoDni"
            type="text"
            inputmode="numeric"
            maxlength="8"
            placeholder="46027897"
            [(ngModel)]="dni"
            (keydown.enter)="buscarReniec()"
          />
          <button
            type="button"
            class="btn btn-secundario"
            [disabled]="buscandoReniec() || dni().length !== 8"
            (click)="buscarReniec()"
          >
            {{ buscandoReniec() ? 'Buscando...' : 'Buscar en RENIEC' }}
          </button>
        </div>

        <label for="rapidoNombre">Nombre completo</label>
        <input
          id="rapidoNombre"
          type="text"
          maxlength="100"
          placeholder="Nombres y apellidos"
          [(ngModel)]="nombre"
        />

        <label for="rapidoTelefono">Teléfono (opcional)</label>
        <input
          id="rapidoTelefono"
          type="text"
          maxlength="50"
          placeholder="999999999"
          [(ngModel)]="telefono"
        />

        <div class="acciones">
          <button type="button" class="btn btn-secundario" (click)="cancelar()" [disabled]="guardando()">
            Cancelar
          </button>
          <button
            type="button"
            class="btn btn-primario"
            [disabled]="guardando() || !nombre().trim()"
            (click)="guardar()"
          >
            {{ guardando() ? 'Guardando...' : 'Guardar y usar en la venta' }}
          </button>
        </div>
      </div>
    </div>
  `,
  styles: `
    .modal-cliente-rapido {
      max-width: 440px;
    }
    .cliente-rapido-sub {
      color: var(--gris);
      font-size: 0.88rem;
      margin: 0.4rem 0 0.6rem;
    }
    .dni-linea {
      display: flex;
      gap: 0.5rem;
    }
    .dni-linea input {
      flex: 1;
    }
  `,
  host: {
    '(document:keydown.escape)': 'cancelar()',
  },
})
export class ClienteRapidoModalComponent {
  private readonly clienteApi = inject(ClienteService);

  /** Titulo contextual (por si el POS u otra pantalla lo personaliza). */
  readonly titulo = input('Nuevo cliente');

  readonly resultado = output<Cliente | null>();

  readonly dni = signal('');
  readonly nombre = signal('');
  readonly telefono = signal('');
  readonly buscandoReniec = signal(false);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly aviso = signal('');

  buscarReniec(): void {
    const dni = this.dni().trim();
    if (!/^\d{8}$/.test(dni) || this.buscandoReniec()) return;
    this.buscandoReniec.set(true);
    this.error.set('');
    this.aviso.set('');
    this.clienteApi.buscarReniec(dni).subscribe({
      next: (p) => {
        this.buscandoReniec.set(false);
        this.nombre.set([p.firstName, p.firstLastName, p.secondLastName].filter(Boolean).join(' '));
        this.aviso.set(`Datos de RENIEC cargados: ${p.fullName}`);
      },
      error: (err) => {
        this.buscandoReniec.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }

  guardar(): void {
    const dni = this.dni().trim();
    const nombre = this.nombre().trim();
    if (!/^\d{8}$/.test(dni)) {
      this.error.set('El DNI debe tener exactamente 8 dígitos numéricos.');
      return;
    }
    if (!nombre) {
      this.error.set('El nombre es obligatorio.');
      return;
    }
    this.guardando.set(true);
    this.error.set('');
    this.clienteApi
      .crear({
        tipoDocumento: 'DNI',
        numeroDocumento: dni,
        nombre,
        telefono: this.telefono().trim() || null,
        direccion: null,
        email: null,
      })
      .subscribe({
        next: (cliente) => this.resultado.emit(cliente),
        error: (err) => {
          this.guardando.set(false);
          this.error.set(mensajeError(err));
        },
      });
  }

  cancelar(): void {
    if (!this.guardando()) this.resultado.emit(null);
  }
}
