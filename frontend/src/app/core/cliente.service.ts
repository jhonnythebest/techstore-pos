import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { CrudService } from './crud.service';
import { Cliente, ClienteRequest, ReniecPersona } from './models';

@Injectable({ providedIn: 'root' })
export class ClienteService extends CrudService<Cliente, ClienteRequest> {
  constructor() {
    super('clientes');
  }

  /** GET /api/reniec/dni?numero=<dni>: datos de la persona para autocompletar. */
  buscarReniec(dni: string): Observable<ReniecPersona> {
    return this.http.get<ReniecPersona>(`${API_URL}/reniec/dni`, { params: { numero: dni } });
  }
}
