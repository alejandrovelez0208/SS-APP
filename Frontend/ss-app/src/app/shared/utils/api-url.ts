import { environment } from 'environments/environment';

/**
 * Convierte una URL relativa de la API en absoluta.
 * Si ya es absoluta, la devuelve sin cambios.
 */
export function resolveApiUrl(path: string | null | undefined): string {
  if (!path) {
    return '';
  }
  if (/^https?:\/\//i.test(path)) {
    return path;
  }

  const baseUrl = environment.apiUrl.replace(/\/api\/?$/, '');
  return `${baseUrl}${path.startsWith('/') ? '' : '/'}${path}`;
}
