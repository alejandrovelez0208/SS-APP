import { isPlatformServer } from '@angular/common';
import { HttpInterceptorFn } from '@angular/common/http';
import { PLATFORM_ID, inject } from '@angular/core';

/**
 * En el servidor las URLs relativas (`/api/...`) no funcionan porque `fetch`
 * exige una URL absoluta. Este interceptor las resuelve contra
 * `API_INTERNAL_URL` (por defecto `http://localhost:8080`).
 */
export const serverApiInterceptor: HttpInterceptorFn = (req, next) => {
  if (!isPlatformServer(inject(PLATFORM_ID))) {
    return next(req);
  }

  const env = (globalThis as { process?: { env?: Record<string, string | undefined> } }).process?.env;
  const base = (env?.['API_INTERNAL_URL'] ?? 'http://localhost:8080').replace(/\/+$/, '');

  if (req.url.startsWith('/')) {
    return next(req.clone({ url: `${base}${req.url}` }));
  }

  // En desarrollo environment.ts usa la URL absoluta http://localhost:8080/api/.
  // En SSR se redirige tambien a API_INTERNAL_URL para respetar el host/puerto
  // interno configurado.
  const localApiMatch = req.url.match(/^https?:\/\/(?:localhost|127\.0\.0\.1):8080(\/.*)?$/i);
  if (localApiMatch) {
    return next(req.clone({ url: `${base}${localApiMatch[1] ?? ''}` }));
  }

  return next(req);
};
