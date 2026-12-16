import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { CrudService } from './crud.service';
import { Rol, Usuario, UsuarioRequest } from './models';

@Injectable({ providedIn: 'root' })
export class UsuarioService extends CrudService<Usuario, UsuarioRequest> {
  constructor() {
    super('usuarios');
  }

  listarRoles(): Observable<Rol[]> {
    return this.http.get<Rol[]>(`${API_URL}/usuarios/roles`);
  }
}
