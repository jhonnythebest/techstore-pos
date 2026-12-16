import { CurrencyPipe, DatePipe } from '@angular/common';
import {
  Component,
  ElementRef,
  HostListener,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin, of, catchError } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { CajaService } from '../../core/caja.service';
import { ClienteService } from '../../core/cliente.service';
import { Cliente, EstadoCajaActual, MetodoPago, Producto, Venta } from '../../core/models';
import { ProductoService } from '../../core/producto.service';
import { VentaService } from '../../core/venta.service';
import { ClienteRapidoService } from '../../shared/cliente-rapido/cliente-rapido.service';

interface ItemCarrito {
  producto: Producto;
  cantidad: number;
}

@Component({
  selector: 'app-ventas',
  imports: [CurrencyPipe, DatePipe, FormsModule],
  templateUrl: './ventas.component.html',
})
export class VentasComponent implements OnInit {
  private readonly ventaApi = inject(VentaService);
  private readonly productoApi = inject(ProductoService);
  private readonly clienteApi = inject(ClienteService);
  private readonly cajaApi = inject(CajaService);
  private readonly clienteRapido = inject(ClienteRapidoService);

  readonly vista = signal<'pos' | 'historial'>('pos');
  readonly productos = signal<Producto[]>([]);
  readonly clientes = signal<Cliente[]>([]);
  readonly metodosPago = signal<MetodoPago[]>([]);
  readonly ventas = signal<Venta[]>([]);

  readonly filtroProducto = signal('');
  readonly filtroHistorial = signal('');
  readonly carrito = signal<ItemCarrito[]>([]);

  readonly tipoDocumento = signal<'BOLETA' | 'FACTURA'>('BOLETA');
  readonly idCliente = signal<number | null>(null);
  readonly idMetodoPago = signal<number | null>(null);
  readonly importeRecibido = signal<number>(0);

  /** Estado del turno de caja: null = aun verificando o fallo la consulta. */
  readonly cajaEstado = signal<EstadoCajaActual | null>(null);
  readonly montoApertura = signal<number>(100);
  readonly abriendoCaja = signal(false);

  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly exito = signal('');
  readonly ventaSeleccionada = signal<Venta | null>(null);
  readonly detalleCargando = signal(false);

  private readonly buscadorInput = viewChild<ElementRef<HTMLInputElement>>('buscadorInput');
  private readonly clienteFinder = viewChild<ElementRef<HTMLInputElement>>('finderInput');

  readonly totalProductosActivos = computed(() => this.productos().filter((p) => p.activo).length);

  // ===== Finder de cliente en el POS (busqueda + alta rapida) =====
  readonly clienteQuery = signal('');
  readonly clientesAbierto = signal(false);
  readonly clientesFiltradosPos = computed(() => {
    const q = this.clienteQuery().trim().toLowerCase();
    const base = this.clientes().filter((c) => c.activo);
    if (!q) return base;
    return base.filter(
      (c) =>
        c.nombre.toLowerCase().includes(q) ||
        c.numeroDocumento.toLowerCase().includes(q) ||
        (c.numeroDocumento && q.split(/\s+/).every((p) => c.numeroDocumento.includes(p))),
    );
  });
  readonly nombreClienteSeleccionado = computed(() => {
    const c = this.clientes().find((x) => x.idCliente === this.idCliente());
    return c ? `${c.nombre} · ${c.tipoDocumento} ${c.numeroDocumento}` : '';
  });

  seleccionarCliente(id: number | null): void {
    this.idCliente.set(id);
    this.clienteQuery.set('');
    this.clientesAbierto.set(false);
  }

  /** Cierra el dropdown despues del blur, dejando que (mousedown) del item dispare primero. */
  cerrarFinderTarde(): void {
    setTimeout(() => this.clientesAbierto.set(false), 150);
  }

  async abrirAltaRapida(): Promise<void> {
    this.clientesAbierto.set(false);
    const cliente = await this.clienteRapido.abrir();
    if (!cliente) return;
    this.clientes.set([cliente, ...this.clientes()]);
    this.seleccionarCliente(cliente.idCliente);
    this.exito.set(`Cliente registrado y seleccionado: ${cliente.nombre}`);
  }

  readonly productosFiltrados = computed(() => {
    const q = this.filtroProducto().trim().toLowerCase();
    return this.productos().filter(
      (p) => p.activo && (!q || p.codigo.toLowerCase().includes(q) || p.nombre.toLowerCase().includes(q)),
    );
  });

  stockAgotado(p: Producto): boolean {
    return p.stock <= 0;
  }

  /** Stock por debajo del minimo: aviso visible con texto, no solo color. */
  stockBajo(p: Producto): boolean {
    return p.stock > 0 && p.stock <= p.stockMinimo;
  }

  setMontoRapido(valor: number | 'exacto'): void {
    this.importeRecibido.set(valor === 'exacto' ? this.totalCarrito() : valor);
  }

  /** Atajos de teclado del POS: F2 buscar, F8 cliente, F9 cobrar. */
  @HostListener('document:keydown', ['$event'])
  onKeydown(e: KeyboardEvent): void {
    if (this.vista() !== 'pos') return;
    if (e.key === 'F2') {
      e.preventDefault();
      this.buscadorInput()?.nativeElement.focus();
    } else if (e.key === 'F8') {
      e.preventDefault();
      this.clienteFinder()?.nativeElement.focus();
    } else if (e.key === 'F9') {
      e.preventDefault();
      if (
        this.carrito().length > 0 &&
        !this.guardando() &&
        this.cajaAbierta() &&
        !this.efectivoInsuficiente()
      ) {
        this.registrarVenta();
      }
    }
  }

  readonly ventasFiltradas = computed(() => {
    const q = this.filtroHistorial().trim().toLowerCase();
    return this.ventas().filter((v) => {
      if (!q) return true;
      const comp = `${v.serie}-${String(v.numero).padStart(8, '0')}`.toLowerCase();
      const cli = (v.cliente?.nombre ?? 'público general').toLowerCase();
      return comp.includes(q) || cli.includes(q) || v.tipoDocumento.toLowerCase().includes(q);
    });
  });

  readonly totalCarrito = computed(() =>
    this.carrito().reduce((sum, item) => sum + item.producto.precio * item.cantidad, 0),
  );
  readonly subtotalCarrito = computed(() => +(this.totalCarrito() / 1.18).toFixed(2));
  readonly igvCarrito = computed(() => +(this.totalCarrito() - this.subtotalCarrito()).toFixed(2));

  readonly esEfectivo = computed(() => {
    const m = this.metodosPago().find((x) => x.idMetodoPago === Number(this.idMetodoPago()));
    return m?.descripcion.toLowerCase() === 'efectivo';
  });

  readonly vuelto = computed(() => {
    if (!this.esEfectivo()) return 0;
    const diff = Number(this.importeRecibido() || 0) - this.totalCarrito();
    return diff > 0 ? diff : 0;
  });

  readonly cajaAbierta = computed(() => this.cajaEstado()?.abierta === true);

  /** El efectivo recibido no cubre el total a cobrar. */
  readonly efectivoInsuficiente = computed(
    () => this.esEfectivo() && Number(this.importeRecibido() || 0) < this.totalCarrito(),
  );

  /** Razon visible del boton de cobro deshabilitado. */
  readonly motivoCobro = computed(() => {
    if (!this.cajaAbierta()) return 'Abre una caja para cobrar.';
    if (this.carrito().length === 0) return 'Agrega productos al carrito para cobrar.';
    if (this.efectivoInsuficiente()) {
      const faltan = (this.totalCarrito() - Number(this.importeRecibido() || 0)).toFixed(2);
      return `El monto recibido es menor al total (faltan S/ ${faltan}).`;
    }
    return '';
  });

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando.set(true);
    forkJoin({
      productos: this.productoApi.listar(),
      clientes: this.clienteApi.listar(),
      metodos: this.ventaApi.listarMetodosPago(),
      ventas: this.ventaApi.listar(),
      // Si solo falla la consulta de caja, el POS sigue cargando (estado en null).
      caja: this.cajaApi.estadoActual().pipe(catchError(() => of(null))),
    }).subscribe({
      next: (res) => {
        this.productos.set(res.productos);
        this.clientes.set(res.clientes);
        this.metodosPago.set(res.metodos);
        this.ventas.set(res.ventas);
        this.cajaEstado.set(res.caja);
        if (res.metodos.length > 0 && !this.idMetodoPago()) {
          this.idMetodoPago.set(res.metodos[0].idMetodoPago);
        }
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  /** Abre el turno de caja desde el propio POS cuando no hay una caja abierta. */
  abrirCaja(): void {
    this.error.set('');
    this.exito.set('');
    this.abriendoCaja.set(true);
    this.cajaApi.abrir(Number(this.montoApertura() || 0)).subscribe({
      next: () => {
        this.abriendoCaja.set(false);
        this.exito.set('Caja abierta correctamente.');
        this.cajaApi.estadoActual().subscribe({
          next: (estado) => this.cajaEstado.set(estado),
          error: () => this.cajaEstado.set(null),
        });
      },
      error: (err) => {
        this.abriendoCaja.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }

  agregarAlCarrito(producto: Producto): void {
    this.error.set('');
    const actual = [...this.carrito()];
    const idx = actual.findIndex((i) => i.producto.idProducto === producto.idProducto);
    if (idx >= 0) {
      if (actual[idx].cantidad >= producto.stock) {
        this.error.set(`Stock máximo alcanzado para ${producto.nombre}`);
        return;
      }
      actual[idx] = { ...actual[idx], cantidad: actual[idx].cantidad + 1 };
    } else {
      actual.push({ producto, cantidad: 1 });
    }
    this.carrito.set(actual);
  }

  cambiarCantidad(idProducto: number, delta: number): void {
    const actual = [...this.carrito()];
    const idx = actual.findIndex((i) => i.producto.idProducto === idProducto);
    if (idx < 0) return;
    const nueva = actual[idx].cantidad + delta;
    if (nueva <= 0) {
      actual.splice(idx, 1);
    } else if (nueva <= actual[idx].producto.stock) {
      actual[idx] = { ...actual[idx], cantidad: nueva };
    }
    this.carrito.set(actual);
  }

  quitarDelCarrito(idProducto: number): void {
    this.carrito.set(this.carrito().filter((i) => i.producto.idProducto !== idProducto));
  }

  registrarVenta(): void {
    this.error.set('');
    this.exito.set('');

    if (this.carrito().length === 0) {
      this.error.set('Agrega al menos un producto al carrito.');
      return;
    }
    if (!this.idMetodoPago()) {
      this.error.set('Selecciona un método de pago.');
      return;
    }
    if (this.tipoDocumento() === 'FACTURA' && !this.idCliente()) {
      this.error.set('Para emitir FACTURA debes seleccionar un cliente con RUC.');
      return;
    }
    if (this.esEfectivo() && Number(this.importeRecibido() || 0) < this.totalCarrito()) {
      this.error.set('El monto recibido en efectivo es menor al total.');
      return;
    }

    this.guardando.set(true);
    this.ventaApi
      .registrar({
        idCliente: this.idCliente() ? Number(this.idCliente()) : null,
        idMetodoPago: Number(this.idMetodoPago()),
        tipoDocumento: this.tipoDocumento(),
        importeRecibido: this.esEfectivo() ? Number(this.importeRecibido()) : this.totalCarrito(),
        items: this.carrito().map((i) => ({
          idProducto: i.producto.idProducto,
          cantidad: i.cantidad,
        })),
      })
      .subscribe({
        next: (venta) => {
          this.guardando.set(false);
          this.carrito.set([]);
          this.importeRecibido.set(0);
          const codigo = `${venta.serie}-${String(venta.numero).padStart(8, '0')}`;
          const vueltoTxt = venta.importeCambio > 0 ? ` · Vuelto: S/ ${venta.importeCambio.toFixed(2)}` : '';
          this.exito.set(`Venta registrada: ${codigo}${vueltoTxt}`);
          this.ventaSeleccionada.set(venta);
          this.cargarDatos();
        },
        error: (err) => {
          this.guardando.set(false);
          this.error.set(mensajeError(err));
        },
      });
  }

  /** Abre el comprobante pidiendo el detalle fresco al backend (GET /api/ventas/{id}). */
  verDetalle(v: Venta): void {
    this.error.set('');
    this.detalleCargando.set(true);
    this.ventaApi.obtener(v.idVenta).subscribe({
      next: (detalle) => {
        this.detalleCargando.set(false);
        this.ventaSeleccionada.set(detalle);
      },
      error: (err) => {
        this.detalleCargando.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }

  codigoComprobante(v: Venta): string {
    return `${v.serie ?? ''}-${String(v.numero ?? 0).padStart(8, '0')}`;
  }

  imprimirComprobante(): void {
    window.print();
  }
}
