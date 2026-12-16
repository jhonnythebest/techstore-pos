import { HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { CrudService } from './crud.service';
import { PageResponse, Producto, ProductoRequest } from './models';

@Injectable({ providedIn: 'root' })
export class ProductoService extends CrudService<Producto, ProductoRequest> {
  constructor() {
    super('productos');
  }

  /** GET /api/productos/page?page=&size=&sort=&q= (paginacion y busqueda en el servidor). */
  listarPaginado(page: number, size: number, q = ''): Observable<PageResponse<Producto>> {
    let params = new HttpParams().set('page', page).set('size', size).set('sort', 'nombre,asc');
    if (q.trim()) {
      params = params.set('q', q.trim());
    }
    return this.http.get<PageResponse<Producto>>(`${API_URL}/productos/page`, { params });
  }
}
