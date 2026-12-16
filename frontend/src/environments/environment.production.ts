/**
 * Entorno de produccion (ng build --configuration production).
 * Usa una URL relativa: nginx (frontend/nginx.conf) reverse-proxea /api hacia
 * el backend, por lo que el mismo build sirve para cualquier dominio.
 */
export const environment = {
  production: true,
  apiUrl: '/api',
};
