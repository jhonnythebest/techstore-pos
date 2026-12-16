import { HttpErrorResponse } from '@angular/common/http';

/** Convierte el error JSON del backend ({ mensaje, errores }) en un texto para el usuario. */
export function mensajeError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que el backend este encendido.';
    }
    const body = err.error;
    if (body && typeof body === 'object') {
      const detalles = body.errores ? Object.values(body.errores as Record<string, string>) : [];
      if (detalles.length > 0) {
        return detalles.join(' · ');
      }
      if (body.mensaje) {
        return String(body.mensaje);
      }
    }
    if (err.status === 401) return 'Sesión no válida. Inicia sesión nuevamente.';
    if (err.status === 404) return 'El registro ya no existe.';
  }
  return 'Ocurrio un error inesperado. Intenta nuevamente.';
}
