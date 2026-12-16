import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

describe('roleGuard', () => {
  const authMock = {
    estaAutenticado: vi.fn(),
    tieneRol: vi.fn(),
  };

  /** Ejecuta el guard de ADMINISTRADOR dentro del contexto de inyeccion de TestBed. */
  const ejecutarGuard = () =>
    TestBed.runInInjectionContext(() =>
      roleGuard('ADMINISTRADOR')({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: authMock }],
    });
    vi.clearAllMocks();
  });

  it('permite el paso a un ADMINISTRADOR autenticado', () => {
    authMock.estaAutenticado.mockReturnValue(true);
    authMock.tieneRol.mockImplementation((rol: string) => rol === 'ADMINISTRADOR');
    expect(ejecutarGuard()).toBe(true);
  });

  it('redirige a /dashboard a un VENDEDOR autenticado', () => {
    authMock.estaAutenticado.mockReturnValue(true);
    authMock.tieneRol.mockImplementation((rol: string) => rol === 'VENDEDOR');
    const resultado = ejecutarGuard();
    expect(resultado).toBeInstanceOf(UrlTree);
    expect(String(resultado)).toBe('/dashboard');
  });

  it('redirige a /login a un usuario no autenticado', () => {
    authMock.estaAutenticado.mockReturnValue(false);
    const resultado = ejecutarGuard();
    expect(resultado).toBeInstanceOf(UrlTree);
    expect(String(resultado)).toBe('/login');
  });
});
