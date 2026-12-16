import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { API_URL } from './api.config';
import { AuthService } from './auth.service';

/**
 * Agrega "Authorization: Bearer <token>" solo a las peticiones hacia la API.
 * En 401 (excepto login) cierra la sesion y regresa al login.
 * En 403 NO cierra la sesion: el error se propaga para que la pagina muestre
 * el mensaje del servidor (ej. un VENDEDOR intentando una accion restringida).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token;

  const peticion =
    token && req.url.startsWith(API_URL)
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(peticion).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !req.url.includes('/auth/login')) {
        auth.cerrarSesion();
      }
      return throwError(() => err);
    }),
  );
};
