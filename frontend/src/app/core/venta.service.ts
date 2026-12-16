import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { MetodoPago, Venta, VentaRequest } from './models';

@Injectable({ providedIn: 'root' })
export class VentaService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/ventas`;

  listar(): Observable<Venta[]> {
    return this.http.get<Venta[]>(this.url);
  }

  obtener(id: number): Observable<Venta> {
    return this.http.get<Venta>(`${this.url}/${id}`);
  }

  registrar(body: VentaRequest): Observable<Venta> {
    return this.http.post<Venta>(this.url, body);
  }

  anular(id: number): Observable<Venta> {
    return this.http.put<Venta>(`${this.url}/${id}/anular`, {});
  }

  listarMetodosPago(): Observable<MetodoPago[]> {
    return this.http.get<MetodoPago[]>(`${API_URL}/metodos-pago`);
  }
}
