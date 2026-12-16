import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { API_URL } from '../../core/api.config';
import { CierreCaja, EstadoCajaActual, MetodoPago, Producto } from '../../core/models';
import { VentasComponent } from './ventas.component';

/** Efectivo va primero: el POS lo selecciona por defecto al terminar la carga. */
const METODOS_PAGO: MetodoPago[] = [
  { idMetodoPago: 1, descripcion: 'Efectivo', activo: true },
  { idMetodoPago: 2, descripcion: 'Tarjeta', activo: true },
];

function productoPrueba(): Producto {
  return {
    idProducto: 7,
    codigo: 'TEC-001',
    nombre: 'Teclado mecanico',
    descripcion: null,
    precioCompra: 60,
    precio: 100,
    stock: 10,
    stockMinimo: 2,
    categoria: { idCategoria: 1, descripcion: 'Perifericos', activo: true },
    activo: true,
  };
}

function cierreAbierto(): CierreCaja {
  return {
    idCierre: 3,
    fechaApertura: '2026-12-16T08:00:00',
    fechaCierre: null,
    montoApertura: 100,
    montoEsperado: 0,
    montoReal: 0,
    diferencia: 0,
    totalVentas: 0,
    observaciones: null,
    estado: 'ABIERTO',
    detalles: [],
  };
}

function cajaCerrada(): EstadoCajaActual {
  return { abierta: false, cierre: null };
}

function cajaAbierta(): EstadoCajaActual {
  return {
    abierta: true,
    cierre: cierreAbierto(),
    totalVentasTurno: 0,
    montoVentasTurno: 0,
    montoEsperadoActual: 100,
    desgloseMetodos: [],
  };
}

describe('VentasComponent - POS consciente de caja', () => {
  let fixture: ComponentFixture<VentasComponent>;
  let httpMock: HttpTestingController;
  let el: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(VentasComponent);
    httpMock = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges(); // dispara ngOnInit -> cargarDatos()
  });

  afterEach(() => {
    httpMock.verify();
  });

  /** Responde las 5 peticiones del forkJoin de cargarDatos() (productos, clientes, metodos, ventas y caja). */
  function responderCargaInicial(caja: EstadoCajaActual): void {
    httpMock.expectOne(`${API_URL}/productos`).flush([productoPrueba()]);
    httpMock.expectOne(`${API_URL}/clientes`).flush([]);
    httpMock.expectOne(`${API_URL}/metodos-pago`).flush(METODOS_PAGO);
    httpMock.expectOne(`${API_URL}/ventas`).flush([]);
    httpMock.expectOne(`${API_URL}/caja/actual`).flush(caja);
    fixture.detectChanges();
  }

  function botonCobrar(): HTMLButtonElement | null {
    return el.querySelector<HTMLButtonElement>('button.cobrar');
  }

  it('con la caja cerrada muestra el aviso de apertura y deshabilita el cobro', () => {
    responderCargaInicial(cajaCerrada());

    expect(el.querySelector('.alerta-error')?.textContent).toContain('No hay una caja abierta');
    expect(el.textContent).toContain('Abre tu turno para cobrar');
    expect(botonCobrar()?.disabled).toBe(true);
    expect(el.querySelector('p.motivo')?.textContent).toContain('Abre una caja para cobrar');
  });

  it('con la caja abierta y carrito vacio mantiene el aviso de agregar productos', () => {
    responderCargaInicial(cajaAbierta());

    expect(botonCobrar()?.disabled).toBe(true);
    expect(el.querySelector('p.motivo')?.textContent).toContain('Agrega productos al carrito');
  });

  it('deshabilita el cobro cuando el efectivo recibido no alcanza y lo habilita cuando cubre el total', () => {
    responderCargaInicial(cajaAbierta());

    // 2 unidades del producto de S/ 100 -> total S/ 200, metodo Efectivo por defecto.
    const btnAgregar = el.querySelector<HTMLButtonElement>('.tabla-pos button');
    expect(btnAgregar?.textContent).toContain('Agregar');
    btnAgregar?.click();
    btnAgregar?.click();
    fixture.detectChanges();

    const inpRecibido = el.querySelector<HTMLInputElement>('#inpRecibido');
    expect(inpRecibido).not.toBeNull();

    inpRecibido!.value = '50';
    inpRecibido!.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(botonCobrar()?.disabled).toBe(true);
    expect(el.querySelector('p.motivo')?.textContent).toContain('faltan');
    expect(el.textContent).toContain('faltan S/ 150.00');

    inpRecibido!.value = '200';
    inpRecibido!.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(botonCobrar()?.disabled).toBe(false);
  });

  it('abrir la caja desde el POS hace POST /api/caja/abrir y recarga el estado actual', () => {
    responderCargaInicial(cajaCerrada());

    const btnAbrir = Array.from(el.querySelectorAll('button')).find(
      (b) => b.textContent?.trim() === 'Abrir caja',
    );
    expect(btnAbrir).toBeDefined();
    btnAbrir!.click();
    fixture.detectChanges();

    const peticion = httpMock.expectOne({ method: 'POST', url: `${API_URL}/caja/abrir` });
    expect(peticion.request.body).toEqual({ montoApertura: 100 });
    peticion.flush(cierreAbierto(), { status: 201, statusText: 'Created' });

    // Tras abrir, el componente vuelve a pedir el estado de la caja.
    httpMock.expectOne({ method: 'GET', url: `${API_URL}/caja/actual` }).flush(cajaAbierta());
    fixture.detectChanges();

    expect(el.textContent).toContain('Caja abierta correctamente.');
    expect(el.textContent).not.toContain('No hay una caja abierta');
  });
});
