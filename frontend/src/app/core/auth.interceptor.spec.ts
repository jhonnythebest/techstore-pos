import { HttpErrorResponse, HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { API_URL } from './api.config';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { LoginResponse } from './models';

const CLAVE_SESION = 'techstore_sesion';

function jwt(exp: number): string {
  const aBase64Url = (obj: unknown) =>
    btoa(JSON.stringify(obj)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `cabecera.${aBase64Url({ exp })}.firma`;
}

/** Guarda en localStorage una sesion valida de VENDEDOR y devuelve su token. */
function sembrarSesion(): string {
  const token = jwt(Math.floor(Date.now() / 1000) + 3600);
  const respuesta: LoginResponse = {
    token,
    tipo: 'Bearer',
    idUsuario: 2,
    nombres: 'Vendedora',
    apellidos: 'Prueba',
    correo: 'vendedora@techstore.com',
    rol: 'VENDEDOR',
  };
  localStorage.setItem(CLAVE_SESION, JSON.stringify(respuesta));
  return token;
}

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let auth: AuthService;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('agrega Authorization: Bearer <token> a las peticiones hacia la API', () => {
    const token = sembrarSesion();
    http.get(`${API_URL}/productos`).subscribe();
    const req = httpMock.expectOne({ method: 'GET', url: `${API_URL}/productos` });
    expect(req.request.headers.get('Authorization')).toBe(`Bearer ${token}`);
    req.flush([]);
  });

  it('no agrega Authorization a URLs externas', () => {
    sembrarSesion();
    http.get('https://terceros.ejemplo.com/api/datos').subscribe();
    const req = httpMock.expectOne('https://terceros.ejemplo.com/api/datos');
    expect(req.request.headers.get('Authorization')).toBeNull();
    req.flush([]);
  });

  it('en 401 limpia la sesion y navega a /login', () => {
    sembrarSesion();
    const errores: HttpErrorResponse[] = [];
    http.get(`${API_URL}/productos`).subscribe({ error: (e) => errores.push(e) });

    const req = httpMock.expectOne(`${API_URL}/productos`);
    req.flush('No autorizado', { status: 401, statusText: 'Unauthorized' });

    auth = TestBed.inject(AuthService);
    expect(auth.sesion()).toBeNull();
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
    expect(errores[0]?.status).toBe(401);
  });

  it('en 401 de /auth/login no cierra la sesion ni navega', () => {
    const errores: HttpErrorResponse[] = [];
    http.post(`${API_URL}/auth/login`, { correo: 'a@techstore.com', clave: 'mala' }).subscribe({
      error: (e) => errores.push(e),
    });

    const req = httpMock.expectOne(`${API_URL}/auth/login`);
    req.flush('Credenciales invalidas', { status: 401, statusText: 'Unauthorized' });

    expect(router.navigate).not.toHaveBeenCalled();
    expect(errores[0]?.status).toBe(401);
  });

  it('en 403 NO cierra la sesion y el error llega al componente', () => {
    sembrarSesion();
    const errores: HttpErrorResponse[] = [];
    http.get(`${API_URL}/usuarios`).subscribe({ error: (e) => errores.push(e) });

    const req = httpMock.expectOne(`${API_URL}/usuarios`);
    req.flush({ mensaje: 'Acceso denegado' }, { status: 403, statusText: 'Forbidden' });

    auth = TestBed.inject(AuthService);
    expect(auth.sesion()).not.toBeNull();
    expect(localStorage.getItem(CLAVE_SESION)).not.toBeNull();
    expect(router.navigate).not.toHaveBeenCalled();
    expect(errores[0]?.status).toBe(403);
    expect(errores[0]?.error).toEqual({ mensaje: 'Acceso denegado' });
  });
});
