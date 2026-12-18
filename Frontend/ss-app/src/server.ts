import {
  AngularNodeAppEngine,
  createNodeRequestHandler,
  isMainModule,
  writeResponseToNodeResponse,
} from '@angular/ssr/node';
import express from 'express';
import { request as httpRequest } from 'node:http';
import { request as httpsRequest } from 'node:https';
import { join } from 'node:path';

const browserDistFolder = join(import.meta.dirname, '../browser');

const app = express();
const angularApp = new AngularNodeAppEngine();

/**
 * Example Express Rest API endpoints can be defined here.
 * Uncomment and define endpoints as necessary.
 *
 * Example:
 * ```ts
 * app.get('/api/{*splat}', (req, res) => {
 *   // Handle API request
 * });
 * ```
 */

/**
 * Serve static files from /browser
 */
function slugify(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/(^-|-$)/g, '');
}

/**
 * 301 desde /profiles/:id a la URL canónica con zona y slug cuando el perfil
 * es público. Si no hay datos, deja pasar a Angular.
 */
app.get(/^\/profiles\/(\d+)\/?$/, async (req, res, next) => {
  try {
    const id = String(req.params[0]);
    const base = (process.env['API_INTERNAL_URL'] ?? 'http://localhost:8080').replace(/\/+$/, '');
    const response = await fetch(`${base}/api/public/listings/by-profile/${id}`);
    if (!response.ok) {
      return next();
    }
    const profile = (await response.json()) as {
      slug?: string;
      zoneSlug?: string;
      city?: string;
    };
    if (profile.slug && profile.zoneSlug && profile.city) {
      return res.redirect(301, `/${slugify(profile.city)}/${profile.zoneSlug}/${profile.slug}`);
    }
    return next();
  } catch {
    return next();
  }
});

/**
 * Proxy local de /api hacia el backend. Permite que el navegador use el mismo
 * origen que el SSR. En producción puede reemplazarse por el reverse proxy.
 */
const RESERVED_FIRST_SEGMENTS = new Set([
  'panel',
  'admin',
  'api',
  'profiles',
  'preview',
  'welcome',
  'terms',
  'privacy',
  'como-verificamos',
  'login',
  'signup',
  'forgot-password',
  'reset-password',
  'verify-email',
  'access-restricted',
  'agency',
]);

app.get(/^\/([^/]+)\/([^/]+)\/([^/]+)\/?$/, async (req, res, next) => {
  try {
    const citySegment = decodeURIComponent(String(req.params[0]));
    const zoneSegment = decodeURIComponent(String(req.params[1]));
    const slugSegment = decodeURIComponent(String(req.params[2]));
    if (RESERVED_FIRST_SEGMENTS.has(citySegment.toLowerCase())) {
      return next();
    }
    const base = (process.env['API_INTERNAL_URL'] ?? 'http://localhost:8080').replace(/\/+$/, '');
    const response = await fetch(
      `${base}/api/public/listings/slug/${encodeURIComponent(slugSegment)}`,
    );
    if (!response.ok) {
      return next();
    }
    const profile = (await response.json()) as {
      slug?: string;
      zoneSlug?: string;
      city?: string;
    };
    if (!profile.slug || !profile.zoneSlug || !profile.city) {
      return next();
    }
    const canonicalPath = `/${slugify(profile.city)}/${profile.zoneSlug}/${profile.slug}`;
    const currentPath = `/${citySegment}/${zoneSegment}/${slugSegment}`;
    if (canonicalPath !== currentPath) {
      return res.redirect(301, canonicalPath);
    }
    return next();
  } catch {
    return next();
  }
});

const apiBase = (process.env['API_INTERNAL_URL'] ?? 'http://localhost:8080').replace(/\/+$/, '');
const apiUrl = new URL(apiBase);

app.use('/api', (req, res) => {
  const client = apiUrl.protocol === 'https:' ? httpsRequest : httpRequest;
  const proxyReq = client(
    {
      protocol: apiUrl.protocol,
      hostname: apiUrl.hostname,
      port: apiUrl.port || (apiUrl.protocol === 'https:' ? 443 : 80),
      path: req.originalUrl,
      method: req.method,
      headers: { ...req.headers, host: apiUrl.host },
    },
    (proxyRes) => {
      res.writeHead(proxyRes.statusCode ?? 502, proxyRes.headers);
      proxyRes.pipe(res);
    },
  );
  proxyReq.on('error', () => {
    if (!res.headersSent) {
      res.status(502).json({ message: 'API unavailable' });
    }
  });
  req.pipe(proxyReq);
});

app.use(
  express.static(browserDistFolder, {
    maxAge: '1y',
    index: false,
    redirect: false,
  }),
);

/**
 * Handle all other requests by rendering the Angular application.
 */
app.use((req, res, next) => {
  angularApp
    .handle(req)
    .then((response) => (response ? writeResponseToNodeResponse(response, res) : next()))
    .catch(next);
});

/**
 * Start the server if this module is the main entry point, or it is ran via PM2.
 * The server listens on the port defined by the `PORT` environment variable, or defaults to 4000.
 */
if (isMainModule(import.meta.url) || process.env['pm_id']) {
  const port = process.env['PORT'] || 4000;
  app.listen(port, (error) => {
    if (error) {
      throw error;
    }

    console.log(`Node Express server listening on http://localhost:${port}`);
  });
}

/**
 * Request handler used by the Angular CLI (for dev-server and during build) or Firebase Cloud Functions.
 */
export const reqHandler = createNodeRequestHandler(app);
