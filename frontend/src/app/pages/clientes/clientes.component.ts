import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { mensajeError } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { ClienteService } from '../../core/cliente.service';
import { Cliente, ClienteRequest } from '../../core/models';
import { ConfirmService } from '../../shared/confirm-modal/confirm-modal.service';

/** DNI = 8 digitos, RUC = 11 digitos, CE = 6 a 12 caracteres alfanumericos. */
function documentoValido(group: AbstractControl): ValidationErrors | null {
  const tipo = group.get('tipoDocumento')?.value as string;
  const numero = ((group.get('numeroDocumento')?.value as string) ?? '').trim();
  if (!numero) {
    return null; // lo cubre el validador "required"
  }
  const reglas: Record<string, { regex: RegExp; mensaje: string }> = {
    DNI: { regex: /^\d{8}$/, mensaje: 'El DNI debe tener 8 dígitos.' },
    RUC: { regex: /^\d{11}$/, mensaje: 'El RUC debe tener 11 dígitos.' },
    CE: { regex: /^[A-Za-z0-9]{6,12}$/, mensaje: 'El carnet de extranjeria debe tener entre 6 y 12 caracteres.' },
  };
  const regla = reglas[tipo];
  return regla && !regla.regex.test(numero) ? { documento: regla.mensaje } : null;
}

@Component({
  selector: 'app-clientes',
  imports: [ReactiveFormsModule],
  templateUrl: './clientes.component.html',
})
export class ClientesComponent implements OnInit {
  private readonly api = inject(ClienteService);
  private readonly fb = inject(FormBuilder);
  private readonly confirm = inject(ConfirmService);
  private readonly auth = inject(AuthService);

  /** Solo ADMINISTRADOR elimina clientes; el VENDEDOR puede crearlos y editarlos (POS). */
  readonly esAdmin = computed(() => this.auth.esAdmin());

  readonly clientes = signal<Cliente[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly buscandoDni = signal(false);
  readonly error = signal('');
  readonly exito = signal('');
  readonly mostrarForm = signal(false);
  readonly editandoId = signal<number | null>(null);

  readonly filtrados = computed(() => {
    const q = this.busqueda().toLowerCase().trim();
    return this.clientes().filter(
      (c) => c.nombre.toLowerCase().includes(q) || c.numeroDocumento.includes(q),
    );
  });

  readonly form = this.fb.nonNullable.group(
    {
      tipoDocumento: ['DNI', [Validators.required]],
      numeroDocumento: ['', [Validators.required, Validators.maxLength(50)]],
      nombre: ['', [Validators.required, Validators.maxLength(100)]],
      direccion: ['', [Validators.maxLength(100)]],
      telefono: ['', [Validators.maxLength(50)]],
      email: ['', [Validators.email, Validators.maxLength(100)]],
    },
    { validators: documentoValido },
  );

  ngOnInit(): void {
    this.cargar();
  }

  /** GET */
  cargar(): void {
    this.cargando.set(true);
    this.api.listar().subscribe({
      next: (datos) => {
        this.clientes.set(datos);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  /** Consulta RENIEC y autocompleta el nombre del cliente (solo DNI de 8 digitos). */
  consultarReniec(): void {
    const tipo = this.form.controls.tipoDocumento.value;
    const numero = this.form.controls.numeroDocumento.value.trim();
    if (tipo !== 'DNI' || !/^\d{8}$/.test(numero) || this.buscandoDni()) {
      return;
    }
    this.buscandoDni.set(true);
    this.error.set('');
    this.exito.set('');
    this.api.buscarReniec(numero).subscribe({
      next: (p) => {
        this.buscandoDni.set(false);
        this.form.patchValue({
          nombre: [p.firstName, p.firstLastName, p.secondLastName].filter(Boolean).join(' '),
        });
        this.exito.set(`Datos de RENIEC cargados para ${p.documentNumber}: ${p.fullName}`);
      },
      error: (err) => {
        this.buscandoDni.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }

  nuevo(): void {
    this.editandoId.set(null);
    this.form.reset({ tipoDocumento: 'DNI', numeroDocumento: '', nombre: '', direccion: '', telefono: '', email: '' });
    this.abrirForm();
  }

  editar(c: Cliente): void {
    this.editandoId.set(c.idCliente);
    this.error.set('');
    this.api.obtener(c.idCliente).subscribe({
      next: (actual) => {
        this.form.reset({
          tipoDocumento: actual.tipoDocumento,
          numeroDocumento: actual.numeroDocumento,
          nombre: actual.nombre,
          direccion: actual.direccion ?? '',
          telefono: actual.telefono ?? '',
          email: actual.email ?? '',
        });
        this.abrirForm();
      },
      error: (err) => this.error.set(mensajeError(err)),
    });
  }

  cancelar(): void {
    this.mostrarForm.set(false);
  }

  /** POST (nuevo) o PUT (editar) */
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.error.set('');
    const id = this.editandoId();
    const datos: ClienteRequest = this.form.getRawValue();
    const peticion = id === null ? this.api.crear(datos) : this.api.actualizar(id, datos);

    peticion.subscribe({
      next: () => {
        this.exito.set(id === null ? 'Cliente creado correctamente.' : 'Cliente actualizado correctamente.');
        this.guardando.set(false);
        this.mostrarForm.set(false);
        this.cargar();
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.guardando.set(false);
      },
    });
  }

  /** DELETE (con dialogo de confirmacion) */
  eliminar(c: Cliente): void {
    this.confirm
      .confirmar({
        titulo: 'Eliminar cliente',
        mensaje: `¿Eliminar al cliente "${c.nombre}"?`,
        textoConfirmar: 'Eliminar',
        peligro: true,
      })
      .then((confirmado) => {
        if (!confirmado) {
          return;
        }
        this.error.set('');
        this.exito.set('');
        this.api.eliminar(c.idCliente).subscribe({
          next: () => {
            this.exito.set('Cliente eliminado correctamente.');
            this.cargar();
          },
          error: (err) => this.error.set(mensajeError(err)),
        });
      });
  }

  private abrirForm(): void {
    this.error.set('');
    this.exito.set('');
    this.mostrarForm.set(true);
  }
}
