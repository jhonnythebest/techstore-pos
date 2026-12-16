import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { mensajeError } from '../../core/api-error';
import { DashboardService } from '../../core/dashboard.service';
import { DashboardResumen } from '../../core/models';

@Component({
  selector: 'app-dashboard',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(DashboardService);

  readonly resumen = signal<DashboardResumen | null>(null);
  readonly cargando = signal(true);
  readonly error = signal('');

  readonly maxVentaDia = computed(() => {
    const datos = this.resumen()?.ventasPorDia?.datos ?? [];
    return Math.max(1, ...datos.map((d) => Number(d || 0)));
  });

  ngOnInit(): void {
    this.api.obtenerResumen().subscribe({
      next: (data) => {
        this.resumen.set(data);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  alturaBarra(valor: number): number {
    return Math.round((Number(valor || 0) / this.maxVentaDia()) * 100);
  }
}
