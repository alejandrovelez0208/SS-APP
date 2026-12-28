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

- GET/PUT /api/panel/listings/{profileId}: consulta y edita el anuncio del dueno.
- POST /api/panel/listings/{profileId}/publish|pause|resume: borrador -> publicar/pausar/reanudar.
- GET /api/panel/listings/{profileId}/preview: vista previa autenticada.
- La ficha publica ordena: titulo, fotos, sellos, WhatsApp/Telegram/compartir, descripcion, servicios, zona, tarifa/horario, disponibilidad.

## Fase 4 - Confianza visible (RF-01, RF-02)

- El detalle publico expone ageVerifiedAt, identityVerifiedAt, photosVerifiedAt y photos[].photosVerified.
- /como-verificamos explica cada nivel y los sellos enlazan a su seccion.
- La marca de foto verificada es por foto (profile_photo.photos_verified), no por perfil.

## Fase 5 - Disponibilidad, contacto y compartir (RF-05, RF-07, RF-08)

- POST/DELETE /api/public/profiles/{id}/available-now: activa/desactiva Disponible ahora (dueno autenticado, TTL configurable).
- GET /api/public/profiles?availableNow=true: filtro sin alterar el orden (boost manda).
- GET /api/public/profiles/{id}/contact?channel=WHATSAPP: redirige a wa.me con mensaje prellenado configurable.
- GET /api/panel/listings/{profileId}/share-assets: URL canonica del anuncio para compartir / QR.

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

## Bloque F - Fase 1 y 2 (RF-27, RF-28, RF-29)

- Tabla ad (1 perfil -> N anuncios), ad_photo, ad_service, ad_modality; ad_slug_history.ad_id.
- Backfill V34: 1 anuncio por perfil conservando titulo, slug, estado, fotos, servicios, modalidades y plan.
- Planes: FREE 3, PRO 3, AGENCY_3 6, AGENCY_8 12 anuncios activos (columna max_profiles como limite de anuncios activos).
- AdService: borradores (max 10/cuenta), publicar (ACTIVE si el perfil cumple auto-aprobacion o `app.ads.require-review=false`; si no, PENDING_REVIEW), pausar, reanudar, editar (editar un ACTIVE lo mantiene ACTIVE cuando cumple auto-aprobacion: edad verificada + portada/fotos APPROVED), aprobar/rechazar con motivo, duplicar, pausa masiva por cuenta/perfil y sincronizacion del estado del perfil (`syncProfileStatus`).
- Reglas: limite por plan, 1 activo por perfil y zona, sin duplicar portada+zona activa, portada APPROVED obligatoria, perfil verificado y cuenta activa.
- Campos ad_* de profile se conservan temporalmente como compatibilidad hasta la fase 3/4 de endpoints y UI.

## Bloque F - Fase 3 y 4 (RF-34, RF-30, RF-31, RF-32)

- Panel: GET/POST /api/panel/listings, GET/PUT /api/panel/listings/{id}, POST /publish|/pause|/resume|/duplicate, GET /preview, /photos-candidates, /share-assets. Alias temporal con mismo contrato y cabecera `Deprecation: true`: /api/panel/ads/** (retiro previsto tras actualizar bundles cacheados).
- Admin: GET /api/admin/listings?status=PENDING_REVIEW, PATCH /api/admin/listings/{id}/approve y PATCH /api/admin/listings/{id}/reject { reason } (solo ADMIN; 401 sin token, 403 USER/MODERATOR).
- Publico: GET /api/public/listings, /api/public/listings/slug/{slug}, /by-profile/{profileId}, /{id}, POST /{id}/view, GET /{id}/contact. Alias temporal con mismo contrato y cabecera `Deprecation: true`: /api/public/ads/**.
- La web publica y el SSR usan la tabla ad; 301 desde slugs historicos, profileSlug y /profiles/{id}.
- Panel "Mis anuncios" (/panel/anuncios) sustituye a /panel/ad: contador de plan, estados, vistas/clics, editar/ver/publicar/pausar/reanudar/duplicar y aviso semanal.
- Asistente /panel/anuncios/new y /panel/anuncios/{id}/edit: 8 pasos, titulo con sugerencias, zona, descripcion, servicios/modalidades, tarifa/horario, selector de fotos APPROVED (pendientes/rechazadas deshabilitadas con motivo), vista previa y publicar; guardado de borrador explicito y al avanzar.
- profile_contact_event.ad_id (V35) para metricas por anuncio.

## Bloque F - Fase 5 (RF-33)

- Bloquear cuenta (PATCH /api/users/{id}/status enabled=false) pausa todos los anuncios ACTIVE de la cuenta.
- Admin al pasar un perfil a PAUSED/INACTIVE y la anunciante al pausar el perfil pausan sus anuncios ACTIVE.
- Desbloquear/activar no reanuda anuncios: quedan PAUSED hasta que la anunciante los reanude.
- PublicAdService excluye perfiles INACTIVE ademas de cuentas no activas/usuarios deshabilitados.

## Bloque F - Fase 6 (RF-35)

- PublicProfileSummaryDto agrega featured, newAd, coverPhotosVerified y services (hasta 3).
- Nueva configuracion app.ads.new-days (ADS_NEW_DAYS, default 7).
- Tarjeta del listado: rejilla 2 columnas movil / 3 escritorio (max 1200px), tarjeta 260-380px, portada 4:5, chips Verificada/Mayor de edad, Destacada/Nueva, Disponible ahora, titulo 2 lineas sobre degradado, meta zona+edad, resumen 1 linea, hasta 3 etiquetas de servicio y tarifa Desde/Consultar.
- Sin telefono ni WhatsApp en la tarjeta; skeleton y carga eager solo en la primera tarjeta.

## Bloque F - Fase 7 (RF-36)

- Migracion V36__plan_pricing_texts.sql fija precios y limites definitivos en la tabla plan: Free 3 anuncios / 0 boosts / 3 fotos; Pro 69.000 / 3 anuncios / 2 boosts / 12 fotos; Agency 3 149.000 / 6 anuncios / 4 boosts; Agency 8 299.000 / 12 anuncios / 12 boosts. max_profiles sigue siendo el limite de anuncios activos.
- SubscriptionServiceImpl y PlanCatalogService leen precio y limite desde la tabla plan en cada consulta; cambiar un valor en la base (o via PATCH /api/admin/plans/{code} para precio/estado/audiencia) se refleja sin desplegar. PlanCode queda solo como fallback alineado. La audiencia (`INDEPENDENT`/`AGENCY`) es la columna `plan.audience` (V41), editable desde admin.
- Nueva pagina publica /precios (PublicPlanApiService -> GET /api/public/plans) con los mismos limites y features que muestra el panel de anuncios; enlace "Planes" en la cabecera del directorio.
- Panel: ProfileStateService carga la suscripcion para mostrar el limite real del plan; Overview, Profiles y Settings muestran "anuncios activos" en lugar de "profiles" y se elimino el maxProfiles hardcodeado (10/1) del mapper.
- Textos de planes actualizados sin promesas de "1 perfil" o "3 perfiles".

## Bloque F - Cierre (E2E y coherencia legacy)

- E2E nuevos en e2e/ads-lifecycle.spec.ts: crear anuncio -> publicar -> ver en listado -> pausar -> detalle publico 404; limite de anuncios activos del plan; fotos PENDING/REJECTED deshabilitadas para seleccionar y portada; slug viejo redirige a URL canonica; desactivar cuenta en admin envia enabled=false (pausa de anuncios cubierta por UserServiceImplTest y AdServiceTest).
- Panel legacy /panel/profiles/:id: el titulo publico del anuncio queda solo lectura y enlaza a /panel/anuncios; el guardado ya no envia adTitle, evitando desincronizar la tabla ad con los campos legados de profile.
- PublicAdServiceTest cubre resolucion de slug viejo via ad_slug_history y 404 publico para anuncios pausados.
- Suite completa en verde: backend mvnw test, frontend 58 pruebas, tsc, build SSR y Playwright 24/24.

## Bloque F - Cierre de separacion perfil/anuncio y completitud

- El registro sigue creando solo Account + Profile; no se crea Ad automaticamente. El perfil es ficha personal (identidad, fotos, verificacion, contacto) y el anuncio es la publicacion (titulo, zona, descripcion, tarifa, servicios, modalidades, horario, portada, estado).
- Nuevo util AdCompleteness y DTOs AdResponseDto.completion/completionSteps: barra de completitud calculada sobre el anuncio (titulo 15, zona 15, resumen 10, descripcion 10, portada aprobada 25, tarifa 10, servicios 5, modalidades 5, horario 5).
- ProfileReadinessService ahora se basa en el anuncio principal del perfil: blockers AD_EXISTS/TITLE/ZONE/PHOTO_APPROVED/AD_ACTIVE/AGE_VERIFIED/EMAIL/IDENTITY_VERIFIED; devuelve adId, completitud del anuncio y recomendaciones de secciones faltantes.
- Frontend: Overview y Mis anuncios muestran "Completitud del anuncio", estado de visibilidad (borrador, en revision, pausado, publicado) y guia para crear/completar/publicar; al crear el primer anuncio se prellena titulo/zona desde el perfil sin persistirlo.
- ProfileDetail ya no edita campos de anuncio (titulo, zona, descripcion, tarifa, servicios, modalidades, horario); muestra enlace a Mis anuncios. El guardado solo envia datos de perfil/contacto.
- Tests: AdCompletenessTest, ProfileReadinessServiceTest, ad-completion.spec.ts y E2E de onboarding/completitud; suites en verde.

## Bloque G - Limpieza del perfil y UX del alta de anuncio (RF-37..RF-41)

- Migracion V37__profile_cleanup_birth_date_ad_defaults.sql:
  - Copia a ad: featured_until, available_now_until, atributos fisicos (hair_color, height_cm, weight_kg, orientation, bust_cm, waist_cm, hips_cm) y textos EN.
  - Anade profile.birth_date + birth_date_estimated, backfill aproximado desde age (1 de enero, marcado para revision).
  - Elimina de profile los campos de anuncio (ad_title, ad_slug, ad_status, ad_published_at, profile_slug, zone_slug, city, headline*, about_*, basic_rate, currency, available_all_day, schedule*, featured_until, available_now_until, age) y las tablas puente profile_services/modalities/departures.
- profile queda solo como "quien es": identidad, birthDate privada (nunca en API publica), datos fisicos por defecto, contacto/canales, fotos y verificacion. d es la unica fuente de verdad del anuncio y del estado publico.
- Edad publica calculada desde birthDate (AgeCalculator, >=18 validado); ProfileResponse expone birthDate/age al usuario autenticado y la API publica solo age.
- AdResponseDto incluye atributos fisicos del anuncio y featuredUntil/availableNowUntil. AdRequest permite editarlos; al crear se copian del perfil. Nuevo endpoint POST /api/panel/listings/{id}/refresh-from-profile para "Actualizar desde mi perfil" (cambio explicito; editar el perfil no modifica anuncios existentes).
- Disponibilidad "Disponible ahora" y boosts ahora actualizan los anuncios del perfil (ad.available_now_until / ad.featured_until).
- Panel: "Mi perfil" sin campos de anuncio ni contador de plan; "Mis anuncios" mantiene plan/limite. Asistente de anuncio en 4 pasos (Lo esencial, Tu anuncio, Fotos, Revisar y publicar) con vista previa en vivo, plantillas de descripcion, checklist, selector de fotos aprobadas con orden/portada, "Crear desde mi perfil" y enlace "Editar datos de la persona" con retorno al borrador. Signup usa birthDate en lugar de age.
- Pruebas: AdServiceTest (defaults desde perfil y refresh explicito), PublicAdServiceTest (edad calculada y sin birthDate en DTO publico), ProfileServiceImplTest (rechazo <18), Playwright actualizado al flujo de 4 pasos.

## Bloque G - Registro solo con datos de la persona

- El registro (signup) ya no solicita ni envia campos del anuncio: se retiraron ciudad base, modalidades, disponibilidad/horario, servicios, salidas y tarifa.
- El formulario de registro conserva: credenciales, alias/nombre del perfil, genero, fecha de nacimiento (18+), color de pelo, estatura, peso, orientacion, nacionalidad, telefono, canales de contacto, web y fotos de la libreria del perfil.
- Los campos de anuncio (zona/ciudad, titulo, descripciones, servicios, modalidades, tarifa y horario) se completan exclusivamente en el asistente de 4 pasos de Mis anuncios, con precarga de los datos de la persona.

## Bloque G - Registro minimo (RF-42)

- El registro de anunciantes (independiente/agencia) pide solo: tipo de cuenta, usuario (userName), email, contrasena, alias publico (nameCompanion) y fecha de nacimiento privada (birthDate, validada 18+). No pide genero, datos fisicos, nacionalidad, telefono, canales, web ni fotos.
- Flujo frontend: paso 0 userName -> paso 1 email+contrasena (crea cuenta y perfil borrador) -> paso 2 alias + fecha de nacimiento -> PATCH /api/profiles/me con { profileName, birthDate } -> finishSignup y entrada al panel.
- El panel muestra el CTA para completar "Mi perfil" (datos de la persona, contacto, fotos) y para crear el primer anuncio en "Mis anuncios".
- Los campos extendidos de la persona se completan exclusivamente en "Mi perfil"; el registro ya no envia phone, gender, country, website, channelIds ni datos fisicos.
- Pruebas: escort-profile-step.spec.ts (solo credenciales y alias/birthDate; bloqueo de menores de 18; sin secciones antiguas) y suite completa de frontend en verde.
- El flujo de miembro (visitante) no cambia.

## Bloque G - Revision previa de anuncios retirada (auto-aprobacion)

- La revision previa del anuncio se considera redundante cuando la persona ya tiene edad verificada y la portada/fotos estan APPROVED: `AdService.publish` pone el anuncio en ACTIVE directamente (con `publishedAt`) en lugar de PENDING_REVIEW.
- `app.ads.require-review` pasa a valer `false` por defecto; si se activa `ADS_REQUIRE_REVIEW=true`, solo se revisaria a mano cuando el perfil no cumpla las condiciones de auto-aprobacion (`canAutoApprove`: edad verificada + portada APPROVED + todas las fotos del anuncio APPROVED).
- `AdService.update` ya no devuelve a PENDING_REVIEW un anuncio ACTIVE al editarlo si cumple auto-aprobacion: sigue ACTIVE (antes desaparecia del sitio al editarlo).
- Anuncios atascados en PENDING_REVIEW pueden activarse volviendo a pulsar "Publicar": `publish` valida y pasa a ACTIVE si son auto-aprobables.
- Pruebas: AdServiceTest (publicar verificado -> ACTIVE; PENDING_REVIEW atascado -> ACTIVE; editar ACTIVE sigue ACTIVE; rechazado corregido y reenviado -> ACTIVE).

## UX asistente - ejemplos de descripcion y vista previa movil

- Las plantillas "Plantilla 1/2/3" se reemplazaron por tarjetas descriptivas: "Atencion personalizada", "Cenas y eventos" y "Visitas con cita previa", con vista previa del texto.
- Si la descripcion corta o larga ya tiene texto, aplicar un ejemplo pide confirmacion antes de reemplazarlo; si ambas estan vacias se aplica directo.
- Tras aplicar un ejemplo se muestra aviso y boton "Deshacer" para restaurar la descripcion anterior. Editar manualmente limpia el estado del ejemplo.
- La vista previa en vivo se mantiene durante todos los pasos; en movil el boton "Ver como visitante" quedo en la cabecera para abrir/cerrar la vista previa en cualquier paso.

## UX multi-anuncio en el panel

- Mis anuncios: resumen con contadores, filtros por estado (Todos, Publicados, En revision, Borradores, Pausados, Rechazados), completitud y siguiente paso por tarjeta, acciones segun estado (Continuar borrador/Corregir/Revisar/Editar, Publicar, Reanudar, Pausar, Duplicar).
- Resumen (/panel/overview): selector de anuncios cuando hay mas de uno; la guia, completitud, estado y boton de edicion usan el anuncio seleccionado.
- Editor: titulo con nombre del anuncio, indicador de guardado, autoguardado para anuncios no publicados y borrador local (localStorage) aislado por cuenta, perfil y anuncio (`ss.adDraft.{accountId}.{profileId}.{adId}`, `new` si aun no hay id), solo con campos de texto y sin imagenes/contacto.
- Para anuncios ACTIVE, avanzar pasos no guarda en servidor; al guardar (`Guardar cambios`) no hay confirmacion de revision: se muestra el resultado real de la respuesta del servidor (si sigue ACTIVE, sigue visible; solo si el backend responde PENDING_REVIEW se avisa revision). Salir con cambios sin guardar pide confirmacion; al volver se ofrece recuperar o descartar el borrador local de la misma cuenta/perfil/anuncio. Al cerrar sesion o en forceLogout se limpian todos los borradores de la cuenta.
- Pruebas E2E: varios anuncios con filtros/edicion correcta, selector en Resumen, edicion de ACTIVE sin confirmacion, borrador local aislado por cuenta y limpieza al cerrar sesion.

## Fix multi-anuncio

- Mis anuncios tolera items sin d y estados desconocidos en contadores sin romper el despliegue de tarjetas.
- Resumen muestra el selector con todos los anuncios de la cuenta, incluso agencias con anuncios en varios perfiles; preselecciona el del perfil activo si existe.

## Eliminar anuncio

- Nuevo endpoint DELETE /api/panel/listings/{id}: verifica propiedad de la cuenta y elimina el anuncio. No borra las fotos de la libreria del perfil; las relaciones del anuncio (ad_photo, ad_service, ad_modality) se eliminan en cascada y los eventos de contacto quedan con ad_id NULL.
- Mis anuncios: boton "Eliminar" por tarjeta con confirmacion destructiva; si el anuncio esta ACTIVE avisa que dejara de ser visible. Se actualiza el listado y si el filtro actual queda vacio vuelve a "Todos".
- Pruebas: AdServiceTest (borrado propio y rechazo de anuncio ajeno) y E2E de eliminacion con confirmacion/cancelacion.

## Bloque I - Vitrina de planes separada por audiencia

- `GET /api/public/plans` expone `audience` (`INDEPENDENT`/`AGENCY`) desde la columna `plan.audience` (V41, editable en admin) y acepta `accountType` opcional para filtrar.
- `/precios` muestra Free/Pro a independientes y Agency 3/8 a agencias; anonimos alternan con pestanas, usuarios autenticados ven solo su grupo.
- Admin conserva todos los planes en Sitio y contenido.

## Bloque H - Analitica diferencial (RF-43 a RF-47)

- `GET /api/panel/analytics/overview?profileId=` devuelve vistas totales y unicas (por `ip_hash`), clics, tasa de contacto (clics / vistas unicas), comparacion con periodo anterior, serie diaria, demanda por dia/hora, metricas por anuncio, impacto de boosts, visibilidad, posicion/total en zona y benchmark anonimo.
- `GET /api/panel/analytics/account` devuelve consolidado y ranking de perfiles para agencias.
- El acceso depende de `plan.analytics` (`SubscriptionDto.analytics`); Free recibe error de negocio y no ve vistas/clics reales en `GET /api/panel/listings` (`analyticsEnabled=false`).
- Panel: ruta `/panel/analytics`, item "Analitica", KPIs, grafico de barras CSS, demanda, anuncios, recomendaciones y selector/ranking para agencia; Free muestra upsell a Pro/Agency y Mis anuncios oculta metricas.
- Configuracion: `analytics_period_days`, `benchmark_min_profiles`.

## SSR dev: evitar ECONNREFUSED al arrancar Angular

- Las rutas :city/:zone pasaron de RenderMode.Prerender a RenderMode.Server: 
g serve/build ya no consultan el backend al iniciar; se renderizan bajo demanda en SSR.
- serverApiInterceptor ahora reescribe tambien URLs absolutas http://localhost:8080/api/... hacia API_INTERNAL_URL en el servidor, no solo las relativas.
- Errores SSR de public-profiles se registran con un mensaje corto indicando backend/API_INTERNAL_URL en vez de volcar HttpErrorResponse completo.
- Build SSR ahora prerenderiza 4 rutas estaticas (welcome, terms, privacy, como-verificamos); las zonas siguen siendo SSR/SEO bajo demanda.

## Sesion vencida en rutas publicas

- AuthSessionService.forceLogout() ahora limpia tokens/usuario y solo navega a /login cuando la ruta actual es protegida (/panel, /admin, /preview). En rutas publicas la sesion vencida se descarta en silencio.
- Evita que un access/refresh token viejo en localStorage redirija a /login al abrir /profiles o un detalle publico (el backend ya ignora tokens invalidos en endpoints publicos).
- logout() explicito sigue navegando siempre a /login.
- Cubierto con tests unitarios de AuthSessionService y E2E en e2e/public-profiles.spec.ts.

## URLs y clases neutras frente a bloqueadores

- Las rutas de API pasaron de /api/public/ads y /api/panel/ads a /api/public/listings y /api/panel/listings para evitar falsos positivos de bloqueadores (reglas genericas sobre el segmento ads).
- La vista previa paso de /preview/ads/:id a /preview/listings/:id; server.ts usa las nuevas rutas publicas.
- Las clases CSS ad-* y ads-* de detalle publico, listado del panel, asistente y selector de Resumen se renombraron a listing-* / listings-*; se conservan nombres internos Java/TS y campos JSON.

## Configuracion, contenido y opciones editables desde admin

- Nuevas tablas V38: app_setting (claves/valores publicos), legal_document, ad_description_template, boost_option, app_option; plan gana featured/cta_label/cta_route.
- Endpoints publicos: GET /api/public/site-config (settings + boostOptions), GET /api/public/legal/{slug}, GET /api/public/options, GET /api/public/reference/nationalities|phone-codes. GET /api/panel/ad-templates para plantillas activas. GET /api/catalogs/types expone tipos de catalogo.
- Endpoints admin: GET/PUT /api/admin/site/settings; CRUD /api/admin/site/legal-documents, /ad-templates, /boost-options, /options; GET /api/admin/plans y PATCH /api/admin/plans/{code} con todos los campos del plan.
- Admin > Sitio y contenido permite editar configuracion, planes, legales, plantillas, boosts y opciones sin redeploy.
- Frontend consume SiteConfigService/AppOptionsService cargados en app initializer; planes usan featured/ctaLabel/ctaRoute/benefits desde backend; boosts y garantia usan boostOptions y settings; legales/terminos/version vienen de backend; se eliminaron perfiles demo y datos de referencia locales.

## HU-01 a HU-08 - Mejoras de perfil (2026-12-21)

- HU-01: la edicion de un anuncio ACTIVE con perfil verificado y fotos aprobadas lo mantiene ACTIVE; el editor muestra el estado real de la respuesta (sin avisos falsos de revision). Si `ADS_REQUIRE_REVIEW=true`, el admin dispone de `GET /api/admin/listings?status=PENDING_REVIEW` y `PATCH /api/admin/listings/{id}/approve|reject` (solo ADMIN) y pantalla `/admin/listings`; publicar un PENDING_REVIEW auto-aprobable lo activa.
- HU-02: alias temporales `/api/panel/ads/**` y `/api/public/ads/**` con el mismo contrato que `/listings` y cabecera `Deprecation: true` (filtro `LegacyDeprecationFilter`); rutas nuevas canonicas sin cabecera. Retiro previsto cuando no queden bundles cacheados.
- HU-03: migracion V41 `plan.audience` con backfill FREE/PRO -> INDEPENDENT y AGENCY_3/8 -> AGENCY; `PATCH /api/admin/plans/{code}` acepta `audience`; `PlanCatalogService` deja de derivar audiencia por code.
- HU-04: migracion V42 backfill de perfiles DRAFT con anuncios ACTIVE; `AdService.syncProfileStatus` se ejecuta al publicar/aprobar/reanudar (perfil -> ACTIVE) y al pausar/eliminar/rechazar/rechazar el ultimo activo (perfil -> DRAFT).
- HU-05: borradores locales `ss.adDraft.{accountId}.{profileId}.{adId}` implementados en `shared/utils/ad-draft-storage.ts`; se limpian al cerrar sesion/forceLogout (via `AuthSessionService.clearSession`). `LoginResponse`/`AuthUser` exponen `accountId`.
- HU-06: al alcanzar el limite de anuncios activos, editor y Mis anuncios muestran CTA "Mejorar plan" hacia `/precios?audience=INDEPENDENT|AGENCY`; `/precios` resalta el plan recomendado de la audiencia.
- HU-07: textos visibles de sitio publico, age gate, autenticacion y panel en espanol (manteniendo el selector ES/EN del perfil); lista blanca `spanish-copy.spec.ts` evita regresiones de cadenas inglesas conocidas.
- HU-08: CI ejecuta tambien en push a `master` y `DEV` manteniendo Node 22 y Angular 21.2.18.

## Ajustes de perfil y panel publicados (2026-12-23)

- Perfil: nuevo campo opcional `profile.contactInstructions` (VARCHAR 300, V43), editable en Mi perfil > Contacto y expuesto en `ProfileResponse` y `PublicProfileDetailDto`; se muestra en el detalle publico como instrucciones de contacto.
- Catalogo publico: la etiqueta "Nueva" usa `ads_new_days` en `app_setting` (V44, default 7, editable desde Admin > Sitio y contenido) con fallback a `ADS_NEW_DAYS`; se aplica solo a anuncios ACTIVE segun `publishedAt`.
- Panel: boton "Soporte" en el layout del panel para cuentas independientes y agencia, usando `support_whatsapp` de la configuracion del sitio con mensaje generico precargado; se oculta si no hay numero configurado.
- Video de perfil: el sello publico se muestra como "Video revisado" para no confundirlo con identidad verificada; subida multipart por defecto ampliada a 15MB para coincidir con `VIDEO_MAX_BYTES` (10s).

## Separacion anuncio vs perfil publico (2026-12-23)

- `PublicProfileDetailDto` (detalle del anuncio) expone `profileAlias` (alias publico `profile.profileName`) separado de `adTitle`/`profileName`, `coverUrl`/`coverPhotoId` y solo las fotos seleccionadas del anuncio (`ad.photos`, aprobadas por la seleccion del anuncio). El enlace al perfil usa `profileId` implicito en `id` (`/perfil/:id`).
- El detalle publico rediseñado conserva el anuncio como protagonista: portada como hero, avatar circular con inicial del alias enlazado al perfil, sellos, galeria del anuncio (portada fuera de grilla, resto en grilla 3/2 + lightbox accesible) y ficha del anuncio (descripcion, datos fisicos, servicios/modalidades, zona/tarifa, disponibilidad, contacto); mantiene selector ES/EN y CTA movil. Incluye enlace "Ver perfil de <alias>" y `volver` al anuncio desde el perfil.
- Nueva ficha publica del perfil: `GET /api/public/profiles/{profileId}/showcase` devuelve `PublicProfileShowcaseDto` con alias, edad, genero, pais/nacionalidad, datos fisicos/medidas, canales, web, instrucciones de contacto, sellos/fechas, video aprobado y **todas las fotos del perfil con moderacion APPROVED y visibilidad PUBLIC** (hasta el limite vigente de 10 por perfil); solo responde si el perfil tiene al menos un anuncio ACTIVE publico. No expone email, usuario de cuenta, fecha de nacimiento ni telefono crudo.
- Frontend: nueva ruta `/perfil/:id` (`PublicProfileShowcasePage`) con hero de alias/avatar, galeria completa, lightbox accesible y datos personales/contacto; se llega desde el alias o "Ver perfil" del anuncio.
- Evento anonimo `GALLERY_OPEN`: `POST /api/public/listings/{id}/gallery-view` (alias `/api/public/ads/{id}/gallery-view`) y `POST /api/public/profiles/{id}/showcase/gallery-view`, registrado una vez por sesion al abrir el lightbox; no altera vistas ni clics. Se habilitaron en SecurityConfig los POST publicos de `view` y `gallery-view`.

## Ajustes UX de la vitrina publica (2026-12-23)

- La ficha publica del perfil titula la galeria "Fotos del perfil" (sin "aprobadas") y muestra todas las fotos aprobadas/publicas (si solo hay una, se ve en la grilla).
- El pais se oculta en la UI cuando coincide con `default_country` configurado; se conserva la ciudad/zona. Los sellos de verificacion no duplican edad cuando el perfil es `IDENTITY_VERIFIED` (solo se muestra "Mayor de edad verificado" si el nivel es `AGE_VERIFIED`).
- Los botones outlined/text del sitio publico usan la paleta dorada/oscura (sin azul por defecto de Material).
- En la ficha del perfil, los canales WhatsApp/Telegram son botones que redirigen via `GET /api/public/profiles/{profileId}/showcase/contact?channel=WHATSAPP|TELEGRAM` (registra el clic anonimo y redirige al numero usando un anuncio activo publico del perfil).
- En el detalle del anuncio, si solo hay una foto seleccionada y es la portada, tambien se muestra como tile en la tarjeta Galeria ademas del hero.

## Zonas visibles y lanzamiento por zona (2026-12-23)

- `GET /api/admin/zones` (ADMIN) lista todas las zonas con `active` y `profileCount`; `PATCH /api/admin/zones/{id}/active` con `{ "active": boolean }` activa u oculta la zona.
- No se permite ocultar la ultima zona activa (409 `BusinessRuleException`).
- La migracion V45 deja activa solo `el-poblado`; las demas zonas permanecen guardadas pero inactivas.
- `AdService` rechaza guardar/publicar anuncios con una zona inactiva; el editor muestra la zona oculta como opcion legado deshabilitada y pide elegir una activa.
- `ZoneApiService` ya no cachea de forma permanente las zonas: los formularios y el catalogo reflejan los cambios sin recargar toda la app.

## HU-09 / HU-10 - Reportes publicos y sitemap por umbral (2026-12-28)

- `POST /api/public/listings/{adId}/report` (alias `/api/public/ads/{adId}/report`) y alias legacy `POST /api/public/profiles/{profileId}/report` aceptan `{ reason, details }`, no exigen sesion y responden 201 con el reporte creado sin datos personales del visitante (sin email ni hash de IP). Motivo vacio responde 400; exceder `reports_rate_limit_per_hour` (app_setting, default 10) responde 429.
- `profile_report` agrega `ad_id` nullable, `urgent` (motivo de menor de edad) y `reporter_ip_hash` (SHA-256 con salt, nunca IP en claro). `GET /api/admin/reports` devuelve `adId`, `urgent` y `ageMinutes`; ordena urgentes primero y luego por antiguedad. `PATCH /api/admin/reports/{id}` acepta `note` opcional para el motivo de la revision, que se registra en auditoria; `hideProfile` deja el perfil INACTIVE y fuera del catalogo.
- `ZoneDto` expone `indexable` calculado en backend con `catalog_index_threshold`; `/sitemap.xml` solo incluye zonas con `indexable=true` y el frontend usa el mismo flag para meta robots.

## HU-09 / HU-10 - Arquitectura

- Los reportes publicos se resuelven por `adId` en la ruta canonica de listings y guardan el perfil asociado; la ruta legacy por perfil deja `ad_id` nulo. La urgencia se clasifica en backend por el motivo (espanol/ingles) y el rate limit usa el hash de IP con el mismo salt de eventos anonimos.
- La cola admin conserva las acciones existentes de revision y agrega nota de resolucion en auditoria. El frontend de la ficha envia `adId ?? id` y separa motivo/detalle.
- La indexabilidad de zonas queda centralizada en `ZoneDto.indexable` para evitar divergencia entre sitemap y meta robots.

## HU-11 - Legales en espanol y consentimiento de registro (2026-12-28)

- Migracion V47 reemplaza los documentos legales `terms` y `privacy` por textos en espanol (Ley 1581 de 2012, Decreto 1377 de 2013, derechos, canal de atencion, transferencias y aviso para visitantes) con version `2026-12-28` y actualiza `terms_version`.
- `POST /api/auth/signup` exige `termsAccepted=true`; sin aceptacion responde 400/422 segun validacion. La cuenta guarda `terms_accepted_version`, `privacy_accepted_version` y `terms_accepted_at`.
- El registro (independiente, agencia y miembro) incluye casilla no preseleccionada con enlaces a Terminos y Politica; el boton de avance permanece deshabilitado hasta marcarla. La pagina publica muestra version y fecha de actualizacion en `/terms` y `/privacy` (alias `/terminos` y `/privacidad`).

## HU-12 - Validacion de Didit (2026-12-28)

- `GET /v3/session/{id}/decision/` de Didit se lee como decision completa (`DiditClient.fetchDecision`): documento, liveness pasivo, face match 1:1 y edad tomada del documento. `IDENTITY_VERIFIED` exige los tres checks configurados en `verification_required_checks` y edad documental >= `minimum_age` (18).
- El webhook `Approved` consulta la decision completa antes de aprobar; si la consulta falla la solicitud queda pendiente. Refresh, reconciliacion y expiracion aplican la misma validacion. El resumen de checks se guarda en `verification_request.provider_checks`; nunca documentos ni selfies.
- Age Estimation standalone exige edad estimada >= `verification_age_pass_min` (23 por defecto) y envia ese umbral configurable como `age_estimation_decline_threshold`; por debajo se escala a Full ID. V48 actualiza `/como-verificamos`.

## HU-14 y HU-17 - Pedidos de pago/planes y trafico interno (2026-12-28)

- `PaymentOrder` agrega `order_type` (`CREDIT_PACK` o `PLAN`), `plan_code`, `period_months` y `rejection_reason`; `pack_id` pasa a nullable. `POST /api/credits/orders/plan` crea pedidos de plan mensual. Aprobar un pedido `PLAN` asigna la suscripcion con `SubscriptionService.assignPlan`; rechazar exige motivo obligatorio y lo expone al anunciante. El comprobante se sirve con content-type detectado y solo ADMIN.
- Admin > Pedidos: lista con filtros, aprobar/rechazar con motivo, visor autenticado de comprobante, contador de pendientes en el menu y formulario de asignacion manual de plan. El panel muestra el motivo de rechazo en Mis pedidos.
- `POST /view`, `/gallery-view`, `/contact` (listings, aliases y showcase) excluyen de VIEW/CONTACT_CLICK/GALLERY_OPEN a sesiones ADMIN/MODERATOR, la cuenta duena del anuncio y user agents internos configurados en `internal_traffic_user_agents`; el resto sigue anonimo con hash de IP y user agent. Los descartes se registran solo en log interno.

## HU-13, HU-15 y HU-16 (2026-12-28)

- Nuevos endpoints admin: `GET/PUT /api/admin/didit/balance` para registrar/consultar saldo y fallo de Didit; `GET /api/admin/ops/today` para contadores de colas y onboarding atascado; `GET /api/admin/funnel?days=&accountType=&zone=` con segmentacion y umbral configurable `funnel_alert_threshold`.
- Settings nuevos en V51: saldo/vencimiento/fallo Didit, destinatarios y frecuencia de avisos (`admin_alert_email`, `admin_alert_whatsapp`, `admin_digest_frequency`, `admin_alert_pending_order_hours`, `admin_alert_low_balance_checks`), umbral de embudo y dias de onboarding pausado.
- `AdminAlertService` envia resumen programado por email/WhatsApp opcional y alertas inmediatas de reporte urgente, saldo Didit bajo, pedidos antiguos; registra envios/fallos en auditoria. Admin > Hoy muestra colas, cuentas atascadas, saldo Didit y ajustes de avisos; Admin > Embudo muestra la conversion filtrada.

## Bajas auditables, notificaciones in-app y dialogos (2026-12-28)

- `GET /api/admin/takedowns` lista las bajas (activas y restauradas) con entidad, cuenta, estado anterior, snapshot JSON, motivo visible para el usuario, nota interna y auditoria de quien creo/restauro.
- `POST /api/admin/takedowns/{id}/restore` restaura la publicacion (perfil a su estado anterior), registra auditoria `TAKEDOWN_RESTORED` y notifica al usuario; la baja registra `PROFILE_TAKEDOWN`.
- `GET /api/panel/notifications` devuelve las notificaciones no leidas de la cuenta autenticada; `POST /api/panel/notifications/{id}/read` las marca como leidas.
- El perfil dado de baja (reporte con `hideProfile`) guarda snapshot y genera una notificacion `MODERATION_TAKEDOWN` visible como banner en el panel.
- Los dialogos de motivo y confirmacion usan `ReasonDialog` / `ConfirmDialog` via `DialogService` (sin `window.prompt/confirm`): rechazo de anuncios, baja desde reportes, rechazo de pedidos, apelacion de verificacion y gestion de contenido/plantillas/boost/opciones en Admin > Contenido.

## HU-14 (parte pendiente) - Compra de plan desde el panel del anunciante (2026-12-28)

- `POST /api/credits/orders/plan` (multipart: `planCode`, `periodMonths` 1-12, `file` de comprobante, `note` opcional) crea un pedido `PLAN` para la cuenta autenticada. El backend valida que la cuenta sea `INDEPENDENT` o `AGENCY`, que la audiencia del plan coincida con el tipo de cuenta, que el plan sea pago, que el periodo este entre 1 y 12 meses, que el comprobante exista (JPG/PNG/WEBP o PDF, maximo 5 MB) y que no exista otro pedido `PLAN` en estado `PENDING` para la cuenta. `amountCop` se calcula con `plan.price_cop` vigente en BD x `periodMonths`.
- `GET /api/credits/orders/me` devuelve pedidos de credito y de plan con `orderType`, `planCode`, `periodMonths`, `amountCop`, `status`, `createdAt` y `rejectionReason`.
- El comprobante de un pedido se sirve por `GET /api/admin/payment-orders/{id}/proof` detectando por contenido imagen o PDF; al aprobar un pedido `PLAN` se asigna la suscripcion activa por `30 * periodMonths` dias aunque el plan en BD use el codigo de tabla `PRO`/`AGENCY_3`/`AGENCY_8`.
- Frontend: en `/precios` un anunciante autenticado ve `Comprar plan` en los planes pagos y navega a `/panel/plan?plan=CODIGO`; los visitantes conservan el CTA original (`ctaRoute`). `/panel/plan` ("Plan y pagos") muestra plan actual, resumen del plan, selector de periodo 1-12 (por defecto 1), total calculado con el precio del plan, instrucciones configuradas en `payment_instructions`, aviso de pago manual, comprobante obligatorio y estado de "Mis pedidos". El listado compartido `app-panel-orders-list` muestra pedidos de creditos y de plan en `/panel/plan` y en `/panel/boosts`.

## Correcciones QA Fase B (2026-12-28)

- Comprobantes de pago (packs y planes): obligatorios, JPG/PNG/WEBP/PDF, máximo 5 MB; ausencia de ile responde 422 con mensaje en español (no 500).
- Asignación manual de plan: PUT /api/admin/subscriptions/{accountId} acepta tanto el código de tabla (PRO, FREE, AGENCY_3, AGENCY_8) como el enum de PlanCode; registra auditoría `PLAN_ASSIGNED_MANUAL` con actor, cuenta y plan.
- Ocultar perfil desde un reporte pausa los anuncios ACTIVE del perfil; al restaurar desde `/admin/takedowns` se restauran los anuncios previamente ACTIVE desde el snapshot y el perfil vuelve a su estado anterior.
- Avisos del operador: el digest respeta `admin_digest_frequency` (chequeo cada minuto con marca `admin_digest_last_run`) y envía a email y/o WhatsApp configurados; los webhooks Didit inválidos incrementan un contador y disparan alerta al superar `admin_alert_webhook_failures`, con reset y auditoría.
- Mensajes de autenticación, validaciones de request, rate limits de contacto/vistas y errores de Didit en español; `/projects` conserva por decisión de producto los textos por defecto del directorio en inglés. Frontend: confirmación al restaurar bajas, textos de admin/panel en español, `lang` inicial de la ficha, carrusel de fotos con fallback sin scroll, limpieza completa del formulario de plan y objetivos táctiles de 44 px en móvil.
