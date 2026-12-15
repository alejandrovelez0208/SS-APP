# ADR 0002 — Contacto medible sin datos personales

## Contexto

El teléfono se mostraba en texto plano: el anunciante no podía demostrar ROI y no había métrica de contacto.

## Decisión

- `GET /api/public/profiles/{id}/contact` registra `CONTACT_CLICK` y responde 302 a `wa.me`.
- `POST /api/public/profiles/{id}/view` registra `VIEW`.
- Se guarda `ip_hash` (SHA-256 con sal) y `user_agent_hash`; nunca IP ni user agent en claro.
- Rate limit por perfil + IP: 30 contactos/hora y 120 vistas/hora (configurable).

## Consecuencias

- El panel podrá mostrar vistas y clics reales.
- No se almacena información personal identificable.
