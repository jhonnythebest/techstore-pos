import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { API_URL } from './api.config';
import { CategoriaService } from './categoria.service';
import { UsuarioService } from './usuario.service';

/**
 * CrudService es abstracto, asi que se prueba a traves de sus servicios reales
 * (CategoriaService -> /api/categorias, UsuarioService -> /api/usuarios).
 */
describe('CrudService', () => {
  let api: CategoriaService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(CategoriaService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('listar hace GET a /api/{recurso}', () => {
    api.listar().subscribe();
    const req = httpMock.expectOne({ method: 'GET', url: `${API_URL}/categorias` });
    req.flush([]);
  });

  it('obtener hace GET a /api/{recurso}/{id}', () => {
    api.obtener(3).subscribe();
    const req = httpMock.expectOne({ method: 'GET', url: `${API_URL}/categorias/3` });
    req.flush({ idCategoria: 3, descripcion: 'Monitores', activo: true });
  });

  it('crear hace POST a /api/{recurso} con el cuerpo enviado', () => {
    const cuerpo = { descripcion: 'Laptops' };
    api.crear(cuerpo).subscribe();
    const req = httpMock.expectOne({ method: 'POST', url: `${API_URL}/categorias` });
    expect(req.request.body).toEqual(cuerpo);
    req.flush({ idCategoria: 9, descripcion: 'Laptops', activo: true });
  });

  it('actualizar hace PUT a /api/{recurso}/{id} con el cuerpo enviado', () => {
    const cuerpo = { descripcion: 'Monitores 4K' };
    api.actualizar(3, cuerpo).subscribe();
    const req = httpMock.expectOne({ method: 'PUT', url: `${API_URL}/categorias/3` });
    expect(req.request.body).toEqual(cuerpo);
    req.flush({ idCategoria: 3, descripcion: 'Monitores 4K', activo: true });
  });

  it('eliminar hace DELETE a /api/{recurso}/{id}', () => {
    api.eliminar(3).subscribe();
    const req = httpMock.expectOne({ method: 'DELETE', url: `${API_URL}/categorias/3` });
    req.flush(null);
  });

  it('cada servicio apunta a su propio recurso', () => {
    const usuarios = TestBed.inject(UsuarioService);
    usuarios.listar().subscribe();
    const req = httpMock.expectOne({ method: 'GET', url: `${API_URL}/usuarios` });
    req.flush([]);
  });
});
