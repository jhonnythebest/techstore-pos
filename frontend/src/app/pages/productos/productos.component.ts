import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { CategoriaService } from '../../core/categoria.service';
import { Categoria, Producto, ProductoRequest } from '../../core/models';
import { ProductoService } from '../../core/producto.service';
import { ConfirmService } from '../../shared/confirm-modal/confirm-modal.service';

/** Regla de negocio: el precio de venta no puede ser menor al precio de compra. */
function precioNoMenorQueCompra(group: AbstractControl): ValidationErrors | null {
  const compra = group.get('precioCompra')?.value;
  const venta = group.get('precio')?.value;
  if (compra == null || venta == null) {
    return null; // lo cubren los validadores "required"
  }
  return Number(venta) < Number(compra) ? { precioMenorACosto: true } : null;
}

@Component({
  selector: 'app-productos',
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './productos.component.html',
})
export class ProductosComponent implements OnInit {
  private readonly api = inject(ProductoService);
  private readonly categoriaApi = inject(CategoriaService);
  private readonly fb = inject(FormBuilder);
  private readonly confirm = inject(ConfirmService);
  private readonly auth = inject(AuthService);

  /** Solo ADMINISTRADOR crea, edita o elimina productos (el VENDEDOR solo consulta). */
  readonly esAdmin = computed(() => this.auth.esAdmin());

  readonly productos = signal<Producto[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly exito = signal('');
  readonly mostrarForm = signal(false);
  readonly editandoId = signal<number | null>(null);
  readonly pagina = signal(0);
  readonly tamano = signal(10);
  readonly totalElementos = signal(0);
  readonly totalPaginas = signal(0);

  readonly form = this.fb.group({
    codigo: ['', [Validators.required, Validators.maxLength(100)]],
    nombre: ['', [Validators.required, Validators.maxLength(100)]],
    descripcion: ['', [Validators.maxLength(200)]],
    idCategoria: [null as number | null, [Validators.required]],
    precioCompra: [0 as number | null, [Validators.required, Validators.min(0)]],
    precio: [null as number | null, [Validators.required, Validators.min(0.01)]],
    stock: [0 as number | null, [Validators.required, Validators.min(0)]],
    stockMinimo: [5 as number | null, [Validators.required, Validators.min(0)]],
  }, { validators: precioNoMenorQueCompra });

  ngOnInit(): void {
    this.cargar();
  }

  /** GET productos (paginado en el servidor) + categorias (para el combo del formulario) */
  cargar(): void {
    this.cargando.set(true);
    forkJoin({
      page: this.api.listarPaginado(this.pagina(), this.tamano(), this.busqueda()),
      categorias: this.categoriaApi.listar(),
    }).subscribe({
      next: (datos) => {
        this.productos.set(datos.page.content);
        this.totalElementos.set(datos.page.totalElements);
        this.totalPaginas.set(datos.page.totalPages);
        this.categorias.set(datos.categorias);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  anterior(): void {
    if (this.pagina() > 0) {
      this.pagina.set(this.pagina() - 1);
      this.cargar();
    }
  }

  siguiente(): void {
    if (this.pagina() < this.totalPaginas() - 1) {
      this.pagina.set(this.pagina() + 1);
      this.cargar();
    }
  }

  /** Busqueda en el servidor: vuelve a la primera pagina y recarga. */
  buscar(valor: string): void {
    this.busqueda.set(valor);
    this.pagina.set(0);
    this.cargar();
  }

  /** Cambia el tamano de pagina y vuelve a la primera. */
  cambiarTamano(valor: string): void {
    const nuevo = Number(valor);
    if (!nuevo || nuevo === this.tamano()) {
      return;
    }
    this.tamano.set(nuevo);
    this.pagina.set(0);
    this.cargar();
  }

  nuevo(): void {
    this.editandoId.set(null);
    this.form.reset({ codigo: '', nombre: '', descripcion: '', idCategoria: null, precioCompra: 0, precio: null, stock: 0, stockMinimo: 5 });
    this.abrirForm();
  }

  /** Pide los datos frescos del producto (GET /{id}) y recien entonces abre el formulario. */
  editar(p: Producto): void {
    this.error.set('');
    this.api.obtener(p.idProducto).subscribe({
      next: (actual) => {
        this.editandoId.set(actual.idProducto);
        this.form.reset({
          codigo: actual.codigo,
          nombre: actual.nombre,
          descripcion: actual.descripcion ?? '',
          idCategoria: actual.categoria?.idCategoria ?? null,
          precioCompra: actual.precioCompra,
          precio: actual.precio,
          stock: actual.stock,
          stockMinimo: actual.stockMinimo,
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
    const datos = this.form.getRawValue() as ProductoRequest;
    const peticion = id === null ? this.api.crear(datos) : this.api.actualizar(id, datos);

    peticion.subscribe({
      next: () => {
        this.exito.set(id === null ? 'Producto creado correctamente.' : 'Producto actualizado correctamente.');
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
  eliminar(p: Producto): void {
    this.confirm
      .confirmar({
        titulo: 'Eliminar producto',
        mensaje: `¿Eliminar el producto "${p.nombre}"?`,
        textoConfirmar: 'Eliminar',
        peligro: true,
      })
      .then((confirmado) => {
        if (!confirmado) {
          return;
        }
        this.error.set('');
        this.exito.set('');
        this.api.eliminar(p.idProducto).subscribe({
          next: () => {
            this.exito.set('Producto eliminado correctamente.');
            // Si la pagina quedara vacia, retrocede una antes de recargar.
            if (this.pagina() > 0 && this.productos().length === 1) {
              this.pagina.set(this.pagina() - 1);
            }
            this.cargar();
          },
          error: (err) => this.error.set(mensajeError(err)),
        });
      });
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.touched && c.invalid;
  }

  private abrirForm(): void {
    this.error.set('');
    this.exito.set('');
    this.mostrarForm.set(true);
  }
}
