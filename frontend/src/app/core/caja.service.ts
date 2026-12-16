import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { CierreCaja, EstadoCajaActual } from './models';

@Injectable({ providedIn: 'root' })
export class CajaService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/caja`;

  listar(): Observable<CierreCaja[]> {
    return this.http.get<CierreCaja[]>(this.url);
  }

  estadoActual(): Observable<EstadoCajaActual> {
    return this.http.get<EstadoCajaActual>(`${this.url}/actual`);
  }

  abrir(montoApertura: number): Observable<CierreCaja> {
    return this.http.post<CierreCaja>(`${this.url}/abrir`, { montoApertura });
  }

  cerrar(idCierre: number, montoReal: number, observaciones: string): Observable<CierreCaja> {
    return this.http.post<CierreCaja>(`${this.url}/${idCierre}/cerrar`, { montoReal, observaciones });
  }
}
