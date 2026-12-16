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
| POST | `/api/verification/requests/{id}/appeal` | Apelación de una solicitud rechazada (RF-17) |

## Admin - Embudo

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/admin/funnel` | Conversión por paso y alerta si registro→publicado < 40% (RF-19) |

## Páginas públicas

- `GET /como-verificamos` (frontend prerenderizado): explica los niveles de verificación.

## Notas

- `VIEW` y `CONTACT_CLICK` no guardan IP ni user agent en claro: solo SHA-256 con sal.
- Los documentos de verificación no se persisten en el flujo Didit.

## Fase 1 - Verificacion sin friccion (RF-15..RF-19)

- Un perfil sin edad verificada no puede pasar a ACTIVE desde el panel.
- Las solicitudes rechazadas aceptan una apelacion via POST /api/verification/requests/{id}/appeal.
- El embudo se guarda en profile_verification_event sin datos personales.
- GET /api/admin/funnel devuelve conversion por paso y alerta interna.

## Fase 2 - Modelo de anuncio (RF-21..RF-23, RF-26)

- profile: ad_title (max 70), ad_slug unico, ad_status (DRAFT|ACTIVE|PAUSED), ad_published_at.
- Listado publico y sitemap solo incluyen anuncios ACTIVE de perfiles verificados.
- GET /api/public/profiles/slug/{slug} resuelve adSlug, profileSlug legado y ad_slug_history.
- GET /api/profiles/{id}/preview devuelve vista previa autenticada del dueno (noindex en frontend).
- El frontend redirige a la URL canonica y el servidor SSR responde 301 para slugs historicos.

## Fase 3 - Mi anuncio y ficha publica (RF-24, RF-25)

- GET/PUT /api/panel/ads/{profileId}: consulta y edita el anuncio del dueno.
- POST /api/panel/ads/{profileId}/publish|pause|resume: borrador -> publicar/pausar/reanudar.
- GET /api/panel/ads/{profileId}/preview: vista previa autenticada.
- La ficha publica ordena: titulo, fotos, sellos, WhatsApp/Telegram/compartir, descripcion, servicios, zona, tarifa/horario, disponibilidad.

## Fase 4 - Confianza visible (RF-01, RF-02)

- El detalle publico expone ageVerifiedAt, identityVerifiedAt, photosVerifiedAt y photos[].photosVerified.
- /como-verificamos explica cada nivel y los sellos enlazan a su seccion.
- La marca de foto verificada es por foto (profile_photo.photos_verified), no por perfil.

## Fase 5 - Disponibilidad, contacto y compartir (RF-05, RF-07, RF-08)

- POST/DELETE /api/public/profiles/{id}/available-now: activa/desactiva Disponible ahora (dueno autenticado, TTL configurable).
- GET /api/public/profiles?availableNow=true: filtro sin alterar el orden (boost manda).
- GET /api/public/profiles/{id}/contact?channel=WHATSAPP: redirige a wa.me con mensaje prellenado configurable.
- GET /api/panel/ads/{profileId}/share-assets: URL canonica del anuncio para compartir / QR.

## Fase 6 - Tarifa, posicion y comparativa (RF-06, RF-09, RF-10)

- La ficha publica oculta Tarifa y horario si no hay datos.
- GET /api/panel/analytics/overview?profileId= devuelve vistas, clics, puesto en zona y promedio anonimo de perfiles parecidos (minimo configurable de perfiles para proteger anonimato).

## Fase 7 - P1 (RF-03, RF-04, RF-11, RF-12, RF-13, RF-14, RF-20)

- Subida de video MP4 <= 10s y 15MB: POST /api/profiles/{id}/video; moderacion en GET/PATCH /api/admin/videos.
- Video aprobado y sello "Video verificado" en la ficha publica.
- cleanHistory en detalle publico (sin reportes REVIEWED en 12 meses).
- Preferencia semanal: GET/POST /api/panel/notifications/weekly; baja publica GET /api/public/weekly/unsubscribe?token=; job semanal configurable.
- Campos headlineEn/aboutShortEn y selector ES/EN en el detalle publico sin cambiar URL.
- share-assets devuelve embedHtml de insignia; panel descarga QR y tarjeta 1080x1920.

## Fase 7.1 - WhatsApp semanal y cobertura

- account.weekly_summary_whatsapp_opt_in y POST /api/panel/notifications/weekly aceptan whatsappOptIn.
- Envio WhatsApp solo si esta autorizado y WHATSAPP_API_URL esta configurado; si no, se omite sin romper el correo.
- Tests unitarios de mappers publicos y de panel; E2E ampliado a 18 pruebas con revision movil del detalle.
