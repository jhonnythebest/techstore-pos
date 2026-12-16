import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { CajaService } from '../../core/caja.service';
import { CierreCaja, EstadoCajaActual } from '../../core/models';

@Component({
  selector: 'app-caja',
  imports: [CurrencyPipe, DatePipe, FormsModule],
  templateUrl: './caja.component.html',
})
export class CajaComponent implements OnInit {
  private readonly cajaApi = inject(CajaService);

  readonly estado = signal<EstadoCajaActual | null>(null);
  readonly historial = signal<CierreCaja[]>([]);
  /** Id del cierre del historial con sus detalles expandidos (null = ninguno). */
  readonly cierreExpandido = signal<number | null>(null);
  readonly montoApertura = signal<number>(100);
  readonly montoReal = signal<number>(0);
  readonly observaciones = signal<string>('');

  readonly cargando = signal(true);
  readonly procesando = signal(false);
  readonly error = signal('');
  readonly exito = signal('');

  readonly diferenciaEstimada = computed(() => {
    const esperado = this.estado()?.montoEsperadoActual ?? 0;
    return Number(this.montoReal() || 0) - esperado;
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    forkJoin({
      actual: this.cajaApi.estadoActual(),
      historial: this.cajaApi.listar(),
    }).subscribe({
      next: (res) => {
        this.estado.set(res.actual);
        this.historial.set(res.historial);
        if (res.actual.abierta && res.actual.montoEsperadoActual != null) {
          this.montoReal.set(res.actual.montoEsperadoActual);
        }
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  /** Muestra u oculta los detalles por metodo de pago de un cierre del historial. */
  toggleDetalle(item: CierreCaja): void {
    this.cierreExpandido.set(this.cierreExpandido() === item.idCierre ? null : item.idCierre);
  }

  abrirCaja(): void {
    this.error.set('');
    this.exito.set('');
    this.procesando.set(true);
    this.cajaApi.abrir(Number(this.montoApertura() || 0)).subscribe({
      next: () => {
        this.procesando.set(false);
        this.exito.set('Caja abierta correctamente.');
        this.cargar();
      },
      error: (err) => {
        this.procesando.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }

  cerrarCaja(): void {
    const id = this.estado()?.cierre?.idCierre;
    if (!id) return;
    this.error.set('');
    this.exito.set('');
    this.procesando.set(true);
    this.cajaApi.cerrar(id, Number(this.montoReal() || 0), this.observaciones()).subscribe({
      next: () => {
        this.procesando.set(false);
        this.observaciones.set('');
        this.exito.set('Caja cerrada y arqueo guardado.');
        this.cargar();
      },
      error: (err) => {
        this.procesando.set(false);
        this.error.set(mensajeError(err));
      },
    });
  }
}
