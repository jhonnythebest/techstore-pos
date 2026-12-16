import { HttpClient, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { API_URL } from './api.config';
import { AuthService } from './auth.service';
import { LoginResponse } from './models';

/** Clave con la que AuthService guarda la sesion en localStorage. */
const CLAVE_SESION = 'techstore_sesion';

/** Construye un JWT de prueba (payload en Base64URL) con la expiracion indicada en segundos. */
function jwt(exp: number): string {
  const aBase64Url = (obj: unknown) =>
    btoa(JSON.stringify(obj)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `cabecera.${aBase64Url({ exp })}.firma`;
}

function sesion(rol: string, token: string): LoginResponse {
  return {
    token,
    tipo: 'Bearer',
    idUsuario: 1,
    nombres: 'Ada',
    apellidos: 'Lovelace',
    correo: 'ada@techstore.com',
    rol,
  };
}

const ahora = () => Math.floor(Date.now() / 1000);

function sembrar(respuesta: LoginResponse): void {
  localStorage.setItem(CLAVE_SESION, JSON.stringify(respuesta));
}

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('login hace POST a /auth/login y persiste la sesion', () => {
    service = TestBed.inject(AuthService);
    const token = jwt(ahora() + 3600);
    const respuesta = sesion('ADMINISTRADOR', token);

    let resultado: LoginResponse | undefined;
    service.login({ correo: 'ada@techstore.com', clave: 'Clave123' }).subscribe((r) => (resultado = r));

    const req = httpMock.expectOne({ method: 'POST', url: `${API_URL}/auth/login` });
    expect(req.request.body).toEqual({ correo: 'ada@techstore.com', clave: 'Clave123' });
    req.flush(respuesta);

    expect(resultado).toEqual(respuesta);
    expect(service.sesion()).toEqual(respuesta);
    expect(service.token).toBe(token);
    expect(service.estaAutenticado()).toBe(true);
    expect(localStorage.getItem(CLAVE_SESION)).toBe(JSON.stringify(respuesta));
  });

  it('restaura de localStorage una sesion con JWT vigente', () => {
    const token = jwt(ahora() + 3600);
    sembrar(sesion('VENDEDOR', token));
    service = TestBed.inject(AuthService);
    expect(service.estaAutenticado()).toBe(true);
    expect(service.token).toBe(token);
  });

  it('un JWT vencido limpia la sesion guardada y estaAutenticado devuelve false', () => {
    sembrar(sesion('ADMINISTRADOR', jwt(ahora() - 3600)));
    service = TestBed.inject(AuthService);
    expect(service.estaAutenticado()).toBe(false);
    expect(service.sesion()).toBeNull();
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
  });

  it('un JWT malformado limpia la sesion guardada y estaAutenticado devuelve false', () => {
    sembrar(sesion('ADMINISTRADOR', 'esto-no-es-un-jwt'));
    service = TestBed.inject(AuthService);
    expect(service.estaAutenticado()).toBe(false);
    expect(service.sesion()).toBeNull();
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
  });

  it('esAdmin es true para ADMINISTRADOR', () => {
    sembrar(sesion('ADMINISTRADOR', jwt(ahora() + 3600)));
    service = TestBed.inject(AuthService);
    expect(service.esAdmin()).toBe(true);
  });

  it('esAdmin es false para VENDEDOR', () => {
    sembrar(sesion('VENDEDOR', jwt(ahora() + 3600)));
    service = TestBed.inject(AuthService);
    expect(service.esAdmin()).toBe(false);
  });

  it('tieneRol compara roles sin importar mayusculas ni espacios', () => {
    sembrar(sesion('Administrador', jwt(ahora() + 3600)));
    service = TestBed.inject(AuthService);
    expect(service.tieneRol('ADMINISTRADOR')).toBe(true);
    expect(service.tieneRol('administrador')).toBe(true);
  });

  it('cerrarSesion limpia la sesion y regresa al login', () => {
    sembrar(sesion('VENDEDOR', jwt(ahora() + 3600)));
    service = TestBed.inject(AuthService);
    service.cerrarSesion();
    expect(service.sesion()).toBeNull();
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('sin sesion, el token es null y estaAutenticado es false', () => {
    service = TestBed.inject(AuthService);
    expect(service.token).toBeNull();
    expect(service.estaAutenticado()).toBe(false);
  });
});
