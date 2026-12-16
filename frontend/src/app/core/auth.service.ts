import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from './api.config';
import { LoginRequest, LoginResponse } from './models';

const CLAVE_STORAGE = 'techstore_sesion';
const ROL_ADMIN = 'ADMINISTRADOR';

/** Payload minimo del JWT que el frontend necesita leer (solo la fecha de expiracion). */
interface JwtPayload {
  exp?: number;
}

/** Decodifica texto Base64URL a UTF-8, agregando el padding '=' que exige atob. */
function decodificarBase64Url(valor: string): string {
  let base64 = valor.replace(/-/g, '+').replace(/_/g, '/');
  const resto = base64.length % 4;
  if (resto !== 0) {
    base64 += '='.repeat(4 - resto);
  }
  const binario = atob(base64);
  const bytes = Uint8Array.from(binario, (caracter) => caracter.charCodeAt(0));
  return new TextDecoder().decode(bytes);
}

/** Decodifica el payload del JWT; devuelve null si el token esta malformado. */
function decodificarJwt(token: string): JwtPayload | null {
  const partes = token.split('.');
  if (partes.length !== 3) {
    return null;
  }
  try {
    return JSON.parse(decodificarBase64Url(partes[1])) as JwtPayload;
  } catch {
    return null;
  }
}

/** True si el JWT es legible y su "exp" aun no vencio. */
function tokenVigente(token: string): boolean {
  const payload = decodificarJwt(token);
  return typeof payload?.exp === 'number' && payload.exp * 1000 > Date.now();
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  /** Datos del usuario logueado (null si no hay sesion). Al restaurarla, descarta JWT vencidos. */
  readonly sesion = signal<LoginResponse | null>(this.leerSesion());

  /** POST /api/auth/login */
  login(credenciales: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, credenciales).pipe(
      tap((resp) => {
        localStorage.setItem(CLAVE_STORAGE, JSON.stringify(resp));
        this.sesion.set(resp);
      }),
    );
  }

  /**
   * True si hay sesion y su JWT sigue vigente.
   * Si el token esta malformado o vencido, limpia la sesion guardada para que
   * un token caducado nunca se trate como autenticado.
   */
  estaAutenticado(): boolean {
    const actual = this.sesion();
    if (!actual) {
      return false;
    }
    if (!tokenVigente(actual.token)) {
      this.limpiarSesion();
      return false;
    }
    return true;
  }

  /** Token vigente de la sesion (null si no hay sesion o el JWT ya expiro). */
  get token(): string | null {
    const actual = this.sesion();
    if (!actual) {
      return null;
    }
    if (!tokenVigente(actual.token)) {
      this.limpiarSesion();
      return null;
    }
    return actual.token;
  }

  /** Indica si el usuario logueado tiene el rol indicado (comparacion sin mayusculas). */
  tieneRol(rol: string): boolean {
    const actual = this.sesion()?.rol;
    if (!actual) {
      return false;
    }
    return actual.trim().toUpperCase() === rol.trim().toUpperCase();
  }

  /** Solo ADMINISTRADOR. Controla el menu Usuarios y la ruta /usuarios. */
  esAdmin(): boolean {
    return this.tieneRol(ROL_ADMIN);
  }

  /** Limpia la sesion guardada y regresa al login. */
  cerrarSesion(): void {
    this.limpiarSesion();
    this.router.navigate(['/login']);
  }

  private limpiarSesion(): void {
    localStorage.removeItem(CLAVE_STORAGE);
    this.sesion.set(null);
  }

  /** Lee la sesion guardada; si el JWT esta malformado o vencido, la borra y devuelve null. */
  private leerSesion(): LoginResponse | null {
    try {
      const texto = localStorage.getItem(CLAVE_STORAGE);
      if (!texto) {
        return null;
      }
      const sesion = JSON.parse(texto) as LoginResponse;
      if (!sesion?.token || !tokenVigente(sesion.token)) {
        localStorage.removeItem(CLAVE_STORAGE);
        return null;
      }
      return sesion;
    } catch {
      localStorage.removeItem(CLAVE_STORAGE);
      return null;
    }
  }
}
