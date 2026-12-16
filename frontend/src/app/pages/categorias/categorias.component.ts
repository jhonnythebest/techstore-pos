import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { mensajeError } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { CategoriaService } from '../../core/categoria.service';
import { Categoria } from '../../core/models';
import { ConfirmService } from '../../shared/confirm-modal/confirm-modal.service';

@Component({
  selector: 'app-categorias',
  imports: [ReactiveFormsModule],
  templateUrl: './categorias.component.html',
})
export class CategoriasComponent implements OnInit {
  private readonly api = inject(CategoriaService);
  private readonly fb = inject(FormBuilder);
  private readonly confirm = inject(ConfirmService);
  private readonly auth = inject(AuthService);

  /** Solo ADMINISTRADOR crea, edita o elimina categorias. */
  readonly esAdmin = computed(() => this.auth.esAdmin());

  readonly categorias = signal<Categoria[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly exito = signal('');
  readonly mostrarForm = signal(false);
  readonly editandoId = signal<number | null>(null);

  readonly filtradas = computed(() => {
    const q = this.busqueda().toLowerCase().trim();
    return this.categorias().filter((c) => c.descripcion.toLowerCase().includes(q));
  });

  readonly form = this.fb.nonNullable.group({
    descripcion: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  /** GET */
  cargar(): void {
    this.cargando.set(true);
    this.api.listar().subscribe({
      next: (datos) => {
        this.categorias.set(datos);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  nuevo(): void {
    this.editandoId.set(null);
    this.form.reset({ descripcion: '' });
    this.abrirForm();
  }

  editar(c: Categoria): void {
    this.editandoId.set(c.idCategoria);
    this.error.set('');
    this.api.obtener(c.idCategoria).subscribe({
      next: (actual) => {
        this.form.reset({ descripcion: actual.descripcion });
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
    const datos = this.form.getRawValue();
    const peticion = id === null ? this.api.crear(datos) : this.api.actualizar(id, datos);

    peticion.subscribe({
      next: () => {
        this.exito.set(id === null ? 'Categoría creada correctamente.' : 'Categoría actualizada correctamente.');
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
  eliminar(c: Categoria): void {
    this.confirm
      .confirmar({
        titulo: 'Eliminar categoría',
        mensaje: `¿Eliminar la categoría "${c.descripcion}"?`,
        textoConfirmar: 'Eliminar',
        peligro: true,
      })
      .then((confirmado) => {
        if (!confirmado) {
          return;
        }
        this.error.set('');
        this.exito.set('');
        this.api.eliminar(c.idCategoria).subscribe({
          next: () => {
            this.exito.set('Categoría eliminada correctamente.');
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
