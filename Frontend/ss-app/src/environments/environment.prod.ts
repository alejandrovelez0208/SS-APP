/**
 * Configuración de producción.
 * Reemplaza a environment.ts durante `ng build --configuration production`.
 * Cambia apiUrl por el dominio real antes de desplegar.
 */
export const environment = {
  production: true,
  apiUrl: '/api/',
  sessionIdleMinutes: 30,
  sessionWarningSeconds: 60,
  demoProfiles: false,
};
