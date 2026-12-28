import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  { path: 'panel/**', renderMode: RenderMode.Client },
  { path: 'admin/**', renderMode: RenderMode.Client },
  { path: 'preview/**', renderMode: RenderMode.Client },
  { path: 'login', renderMode: RenderMode.Client },
  { path: 'signup', renderMode: RenderMode.Client },
  { path: 'forgot-password', renderMode: RenderMode.Client },
  { path: 'reset-password', renderMode: RenderMode.Client },
  { path: 'verify-email', renderMode: RenderMode.Client },
  { path: 'access-restricted', renderMode: RenderMode.Client },
  { path: 'welcome', renderMode: RenderMode.Prerender },
  { path: 'terms', renderMode: RenderMode.Prerender },
  { path: 'terminos', renderMode: RenderMode.Prerender },
  { path: 'privacy', renderMode: RenderMode.Prerender },
  { path: 'privacidad', renderMode: RenderMode.Prerender },
  { path: 'como-verificamos', renderMode: RenderMode.Prerender },
  { path: 'profiles/:id', renderMode: RenderMode.Server },
  { path: 'perfil/:id', renderMode: RenderMode.Server },
  {
    // Renderizado bajo demanda en SSR. Antes era Prerender y al arrancar
    // `ng serve`/build consultaba el backend antes de estar listo, generando
    // errores ECONNREFUSED en desarrollo.
    path: ':city/:zone',
    renderMode: RenderMode.Server,
  },
  { path: ':city/:zone/:profileSlug', renderMode: RenderMode.Server },
  { path: 'profiles', renderMode: RenderMode.Server },
  { path: '**', renderMode: RenderMode.Server },
];
