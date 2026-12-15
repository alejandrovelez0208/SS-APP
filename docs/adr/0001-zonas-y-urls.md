# ADR 0001 — Zonas y URLs canónicas

## Contexto

El catálogo usaba `/profiles/:id`, sin zona ni señal semántica. El SEO orgánico es el único canal disponible.

## Decisión

- Tabla `zone` con `slug`, `city`, `city_slug`, SEO y texto introductorio.
- `profile.zone_slug` y `profile.profile_slug` único.
- URL canónica `/{citySlug}/{zoneSlug}/{profileSlug}`.
- `/profiles/:id` se mantiene y redirige en cliente; el 301 real llegará con SSR.

## Consecuencias

- Añadir zona = insertar filas, sin deploy.
- Las páginas de zona solo se indexan si tienen inventario (≥5 perfiles en el futuro).
