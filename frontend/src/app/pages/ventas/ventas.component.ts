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
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { CajaService } from '../../core/caja.service';
import { ClienteService } from '../../core/cliente.service';
import { Cliente, MetodoPago, Producto, Venta } from '../../core/models';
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
  private readonly clienteRapido = inject(ClienteRapidoService);
  private readonly cajaApi = inject(CajaService);
  readonly auth = inject(AuthService);

  readonly vista = signal<'pos' | 'historial'>('pos');
  readonly productos = signal<Producto[]>([]);
  readonly clientes = signal<Cliente[]>([]);
  readonly metodosPago = signal<MetodoPago[]>([]);
  readonly ventas = signal<Venta[]>([]);
  readonly cajaAbierta = signal(true);

  readonly filtroProducto = signal('');
  readonly filtroHistorial = signal('');
  readonly carrito = signal<ItemCarrito[]>([]);

  readonly tipoDocumento = signal<'BOLETA' | 'FACTURA'>('BOLETA');
  readonly idCliente = signal<number | null>(null);
  readonly idMetodoPago = signal<number | null>(null);
  readonly importeRecibido = signal<number>(0);

  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly anulandoId = signal<number | null>(null);
  readonly error = signal('');
  readonly exito = signal('');
  readonly ventaSeleccionada = signal<Venta | null>(null);

  private readonly buscadorInput = viewChild<ElementRef<HTMLInputElement>>('buscadorInput');
  private readonly clienteFinder = viewChild<ElementRef<HTMLInputElement>>('finderInput');

  readonly totalProductosActivos = computed(() => this.productos().filter((p) => p.activo).length);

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

  stockBajo(p: Producto): boolean {
    return p.stock > 0 && p.stock <= p.stockMinimo;
  }

  setMontoRapido(valor: number | 'exacto'): void {
    this.importeRecibido.set(valor === 'exacto' ? this.totalCarrito() : valor);
  }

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
      if (this.carrito().length > 0 && !this.guardando()) {
        this.registrarVenta();
      }
    }
  }

  readonly ventasFiltradas = computed(() => {
    const q = this.filtroHistorial().trim().toLowerCase();
    return this.ventas().filter((v) => {
      if (!q) return true;
      const comp = `${v.serie}-${String(v.numero).padStart(8, '0')}`.toLowerCase();
      const cli = (v.cliente?.nombre ?? 'publico general').toLowerCase();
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
      caja: this.cajaApi.estadoActual(),
    }).subscribe({
      next: (res) => {
        this.productos.set(res.productos);
        this.clientes.set(res.clientes);
        this.metodosPago.set(res.metodos);
        this.ventas.set(res.ventas);
        this.cajaAbierta.set(res.caja.abierta);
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
  agregarAlCarrito(producto: Producto): void {
    this.error.set('');
    const actual = [...this.carrito()];
    const idx = actual.findIndex((i) => i.producto.idProducto === producto.idProducto);
    if (idx >= 0) {
      if (actual[idx].cantidad >= producto.stock) {
        this.error.set(`Stock maximo alcanzado para ${producto.nombre}`);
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

    if (!this.cajaAbierta()) {
      this.error.set('Debe abrir caja antes de registrar una venta.');
      return;
    }
    if (this.carrito().length === 0) {
      this.error.set('Agrega al menos un producto al carrito.');
      return;
    }
    if (!this.idMetodoPago()) {
      this.error.set('Selecciona un metodo de pago.');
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

  anularVenta(v: Venta): void {
    const codigo = this.codigoComprobante(v);
    if (!window.confirm(`¿Anular el comprobante ${codigo}? Se repondrá el stock de los productos.`)) {
      return;
    }
    this.error.set('');
    this.exito.set('');
    this.anulandoId.set(v.idVenta);

    this.ventaApi.anular(v.idVenta).subscribe({
      next: () => {
        this.anulandoId.set(null);
        this.exito.set(`Venta ${codigo} anulada y stock repuesto correctamente.`);
        this.cargarDatos();
      },
      error: (err) => {
        this.anulandoId.set(null);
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
