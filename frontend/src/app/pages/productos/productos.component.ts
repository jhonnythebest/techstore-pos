import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { CategoriaService } from '../../core/categoria.service';
import { Categoria, Producto, ProductoRequest } from '../../core/models';
import { ProductoService } from '../../core/producto.service';
import { ConfirmService } from '../../shared/confirm-modal/confirm-modal.service';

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

  readonly productos = signal<Producto[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly busqueda = signal('');
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly exito = signal('');
  readonly mostrarForm = signal(false);
  readonly editandoId = signal<number | null>(null);

  readonly filtrados = computed(() => {
    const q = this.busqueda().toLowerCase().trim();
    return this.productos().filter(
      (p) =>
        p.codigo.toLowerCase().includes(q) ||
        p.nombre.toLowerCase().includes(q) ||
        p.categoria?.descripcion.toLowerCase().includes(q),
    );
  });

  readonly form = this.fb.group({
    codigo: ['', [Validators.required, Validators.maxLength(100)]],
    nombre: ['', [Validators.required, Validators.maxLength(100)]],
    descripcion: ['', [Validators.maxLength(200)]],
    idCategoria: [null as number | null, [Validators.required]],
    precioCompra: [0 as number | null, [Validators.required, Validators.min(0)]],
    precio: [null as number | null, [Validators.required, Validators.min(0.01)]],
    stock: [0 as number | null, [Validators.required, Validators.min(0)]],
    stockMinimo: [5 as number | null, [Validators.required, Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  /** GET productos + categorias (para el combo del formulario) */
  cargar(): void {
    this.cargando.set(true);
    forkJoin({ productos: this.api.listar(), categorias: this.categoriaApi.listar() }).subscribe({
      next: (datos) => {
        this.productos.set(datos.productos);
        this.categorias.set(datos.categorias);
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
    this.form.reset({ codigo: '', nombre: '', descripcion: '', idCategoria: null, precioCompra: 0, precio: null, stock: 0, stockMinimo: 5 });
    this.abrirForm();
  }

  editar(p: Producto): void {
    this.editandoId.set(p.idProducto);
    this.form.reset({
      codigo: p.codigo,
      nombre: p.nombre,
      descripcion: p.descripcion ?? '',
      idCategoria: p.categoria?.idCategoria ?? null,
      precioCompra: p.precioCompra,
      precio: p.precio,
      stock: p.stock,
      stockMinimo: p.stockMinimo,
    });
    this.abrirForm();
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
