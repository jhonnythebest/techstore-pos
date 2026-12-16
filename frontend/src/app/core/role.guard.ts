import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Guarda de ruta por rol. Exige sesion iniciada y, si se indican roles,
 * que el usuario tenga uno de ellos:
 *   - sin sesion            -> redirige a /login
 *   - sesion sin el rol     -> redirige a /dashboard (queda logueado)
 *   - sesion con el rol     -> permite el paso
 * Uso: canActivate: [roleGuard('ADMINISTRADOR')]
 */
export function roleGuard(...roles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (!auth.estaAutenticado()) {
      return router.createUrlTree(['/login']);
    }
    const autorizado = roles.length === 0 || roles.some((rol) => auth.tieneRol(rol));
    return autorizado ? true : router.createUrlTree(['/dashboard']);
  };
}
