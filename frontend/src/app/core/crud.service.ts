import { HttpClient } from '@angular/common/http';
import { inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';

/**
 * Servicio CRUD generico: expone los 4 metodos HTTP que pide el enunciado.
 *   GET    /api/<recurso>        -> listar()
 *   GET    /api/<recurso>/{id}   -> obtener(id)
 *   POST   /api/<recurso>        -> crear(body)
 *   PUT    /api/<recurso>/{id}   -> actualizar(id, body)
 *   DELETE /api/<recurso>/{id}   -> eliminar(id)
 */
export abstract class CrudService<T, R> {
  protected readonly http = inject(HttpClient);
  private readonly url: string;

  protected constructor(recurso: string) {
    this.url = `${API_URL}/${recurso}`;
  }

  listar(): Observable<T[]> {
    return this.http.get<T[]>(this.url);
  }

  obtener(id: number): Observable<T> {
    return this.http.get<T>(`${this.url}/${id}`);
  }

  crear(body: R): Observable<T> {
    return this.http.post<T>(this.url, body);
  }

  actualizar(id: number, body: R): Observable<T> {
    return this.http.put<T>(`${this.url}/${id}`, body);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
