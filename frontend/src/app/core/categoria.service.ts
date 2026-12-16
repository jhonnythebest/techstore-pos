import { Injectable } from '@angular/core';
import { CrudService } from './crud.service';
import { Categoria, CategoriaRequest } from './models';

@Injectable({ providedIn: 'root' })
export class CategoriaService extends CrudService<Categoria, CategoriaRequest> {
  constructor() {
    super('categorias');
  }
}
