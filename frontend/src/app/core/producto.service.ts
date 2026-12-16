import { Injectable } from '@angular/core';
import { CrudService } from './crud.service';
import { Producto, ProductoRequest } from './models';

@Injectable({ providedIn: 'root' })
export class ProductoService extends CrudService<Producto, ProductoRequest> {
  constructor() {
    super('productos');
  }
}
