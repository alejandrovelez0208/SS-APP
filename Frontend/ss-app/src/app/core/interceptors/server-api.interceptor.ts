import { isPlatformServer } from '@angular/common';
import { HttpInterceptorFn } from '@angular/common/http';
import { PLATFORM_ID, inject } from '@angular/core';

/**
 * En el servidor las URLs relativas (`/api/...`) no funcionan porque `fetch`
 * exige una URL absoluta. Este interceptor las resuelve contra
 * `API_INTERNAL_URL` (por defecto `http://localhost:8080`).
 */
export const serverApiInterceptor: HttpInterceptorFn = (req, next) => {
  if (!isPlatformServer(inject(PLATFORM_ID)) || !req.url.startsWith('/')) {
    return next(req);
  }

  const env = (globalThis as { process?: { env?: Record<string, string | undefined> } }).process?.env;
  const base = (env?.['API_INTERNAL_URL'] ?? 'http://localhost:8080').replace(/\/+$/, '');
  return next(req.clone({ url: `${base}${req.url}` }));
};
