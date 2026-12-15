# SS-App — API pública

Base: `/api/public`

## Perfiles

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/profiles?search=&city=&zone=&gender=&serviceId=&modalityId=&page=&size=` | Listado público filtrable |
| GET | `/profiles/{id}` | Detalle por id |
| GET | `/profiles/slug/{slug}` | Detalle por slug canónico |
| POST | `/profiles/{id}/view` | Registra `VIEW` (rate limit por IP hasheada) |
| GET | `/profiles/{id}/contact` | Registra `CONTACT_CLICK` y redirige 302 a WhatsApp |
| POST | `/profiles/{id}/report` | Reporte de perfil |

## Zonas

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/zones` | Zonas activas con `profileCount` |

## SEO

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/sitemap.xml` | Perfiles y zonas con URL absoluta y `lastmod` |
| GET | `/robots.txt` | `Sitemap` absoluto y `Disallow` de panel/admin |

## Verificación

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/verification/me` | Estado de verificación |
| POST | `/api/verification/account` | Solicitud manual (flujo heredado) |
| POST | `/api/verification/didit/session` | Crea sesión hosteada |
| POST | `/api/verification/didit/refresh` | Consulta estado del proveedor |
| POST | `/api/verification/provider/didit/webhook` | Webhook firmado |

## Notas

- `VIEW` y `CONTACT_CLICK` no guardan IP ni user agent en claro: solo SHA-256 con sal.
- Los documentos de verificación no se persisten en el flujo Didit.
