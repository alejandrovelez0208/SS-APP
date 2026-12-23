# SS-App — Arquitectura

## Stack

- **Frontend:** Angular 21 (SPA), features bajo `src/app/features`, servicios `*.api.service.ts` y estado `*.state.service.ts`.
- **Backend:** Spring Boot 4, Java 17 target, PostgreSQL, Flyway, JWT, Cloudflare R2.
- **Verificación:** Didit (API v3, flujo hosteado + webhook firmado).
- **Almacenamiento:** R2 público (`ss-app`) para fotos; R2 privado (`ss-app-verification-private`) para documentos.

## Módulos backend (`com.webapplication.ss_app`)

| Paquete | Responsabilidad |
|---|---|
| `controller` | API pública, panel y admin |
| `service/interfaz` + `service/impl` | Reglas de negocio |
| `repositories/interfaz` | Spring Data JPA |
| `entity` | Modelo persistente |
| `dtos` | Request/response separados de entidades |
| `config` | Seguridad, R2, CORS, OpenAPI |
| `security` | JWT y verificación de webhooks Didit |

## Datos clave

- `profile`: perfil público, `profile_slug` único, `zone_slug`.
- `zone`: zonas activas con SEO y conteo de perfiles.
- `profile_contact_event`: eventos `VIEW` / `CONTACT_CLICK` con hash de IP (sin IP en claro).
- `verification_request`: estado de verificación y referencia del proveedor.
- `profile_boost` / créditos: pendientes (Fase 2).

## Reglas de publicación

Un perfil es público si: `status = ACTIVE`, `verification_status = VERIFIED`, cuenta `ACTIVE` y usuario habilitado. Además, las fotos visibles son solo `APPROVED` + `PUBLIC`.

## Decisiones

- Sin documentos persistidos (P0-6): la evidencia queda en Didit; se guarda proveedor, referencia, veredicto y fechas.
- Configuración en datos: zonas y planes no se hardcodean.
- URLs canónicas por zona: `/{citySlug}/{zoneSlug}/{profileSlug}`; `/profiles/:id` redirige en cliente (301 real requiere SSR).

## Fase 1 - Verificacion sin friccion

- profile_verification_event: embudo signup_started -> profile_published -> paid, sin datos personales.
- verification_appeal: apelaciones de verificaciones rechazadas.
- El registro no exige verificacion; pasar a ACTIVE exige AGE_VERIFIED o IDENTITY_VERIFIED.
- Pantalla publica /como-verificamos y pantalla previa de transparencia en el panel.

## Fase 2 - Perfil vs anuncio (Fase 1)

- Campos de anuncio sobre profile: ad_title, ad_slug unico, ad_status, ad_published_at (migracion V27).
- ad_slug_history guarda slugs anteriores para redirecciones 301.
- El DTO publico expone adTitle/adSlug y ya no devuelve profileName real.
- DRAFT/PAUSED no responden en la API publica; preview autenticada en /api/profiles/{id}/preview.

## Fases 5-7 - Disponibilidad, analitica y confianza

- available_now_until: estado Disponible ahora con TTL configurable (120 min).
- profile_video: video MP4 <= 10s moderado antes de publicarse; sello Video verificado.
- profile_verification_event: embudo interno sin datos personales; /api/admin/funnel.
- verification_appeal: apelaciones de verificaciones rechazadas.
- analytics del panel: vistas, clics, puesto en zona (mismo orden publico) y comparativa anonima con minimo de perfiles comparable.
- weekly_summary_opt_in / weekly_unsubscribe_token: resumen semanal por email con baja de un clic (cron configurable).
- Ad fields (Fase 1 del modelo anuncio): ad_title, ad_slug, ad_status, ad_published_at; ad_slug_history para 301.
- i18n: headline_en, about_short_en; selector ES/EN en detalle publico.
- Variables relevantes: SUPPORT_WHATSAPP, BRAND_NAME, WHATSAPP_MESSAGE_TEMPLATE, AVAILABLE_NOW_TTL_MINUTES, ANALYTICS_PERIOD_DAYS, BENCHMARK_MIN_PROFILES, VIDEO_MAX_BYTES, VIDEO_MAX_DURATION_SECONDS, WEEKLY_CRON.

## Bloque I - Planes por tipo de cuenta

- `PublicPlanDto.audience` separa planes de independiente y agencia; `/api/public/plans?accountType=` filtra desde backend.
- `/precios` usa selector para visitantes anonimos y muestra solo el grupo de la cuenta autenticada.

## Bloque H - Analitica diferencial

- `panel_analytics` combina eventos `profile_contact_event` (`VIEW`, `CONTACT_CLICK`) con `profile_boost`: vistas unicas por `ip_hash`, CTR, comparativa con periodo anterior, serie diaria, demanda por dia/hora, metricas por anuncio e impacto de boosts.
- El acceso se controla desde `plan.analytics`; `SubscriptionDto` expone `analytics` y `GET /api/panel/listings` expone `analyticsEnabled`.
- Endpoints: `GET /api/panel/analytics/overview?profileId=` (perfil) y `GET /api/panel/analytics/account` (consolidado y ranking de agencia).
- Frontend: `/panel/analytics` con vista Free (upsell), Pro (dashboard) y Agency (ranking + selector); Mis anuncios oculta metricas en Free.
- Variables: `ANALYTICS_PERIOD_DAYS`, `BENCHMARK_MIN_PROFILES`.

## Bloque G - Perfil vs anuncio definitivo

- profile: identidad personal, birth_date privada, atributos fisicos por defecto, contacto/canales, libreria de fotos y verificacion.
- d: titulo, slug, zona/ciudad, descripciones, tarifa, horario, servicios/modalidades, fotos seleccionadas, atributos fisicos editables, portada, featured_until, available_now_until, estado/moderacion. El anuncio es la unica fuente del contenido publico.
- PublicProfileServiceImpl legacy delega en PublicAdService; AdminProfileServiceImpl conserva el shape del panel admin sin leer campos eliminados de profile.
- Alta de anuncio en 4 pasos con vista previa en vivo y defaults copiados del perfil; boton explicito "Actualizar desde mi perfil".

## HU-01 a HU-08 - Revision, audiencia, estado, borradores, CTA e idioma

- Revision: `canAutoApprove` (edad verificada + portada APPROVED + fotos del anuncio APPROVED) mantiene ACTIVE al publicar/editar; `ADS_REQUIRE_REVIEW=true` habilita revision manual con respaldo admin (`AdminAdController` + `AdminListings` en frontend). El editor refleja la respuesta real del API.
- Compatibilidad: `PanelAdController` y `PublicAdController` mapean ruta canonica + alias legacy; `LegacyDeprecationFilter` agrega `Deprecation: true` solo a `/api/panel/ads*` y `/api/public/ads*`.
- Planes: `plan.audience` (V41) es dato editable en admin; `PlanCatalogService` filtra por columna y expone `audience` en la API publica; sin mapeos por code.
- Estados: `AdService.syncProfileStatus` mantiene coherencia perfil/anuncio (al menos un AD ACTIVE => perfil ACTIVE; sin activos => DRAFT); V42 corrige datos existentes.
- Borradores locales: `shared/utils/ad-draft-storage.ts` aisla por cuenta/perfil/anuncio y `AuthSessionService` limpia los de la cuenta al cerrar sesion o en forceLogout. No se guardan imagenes ni contacto.
- CTA de limite: editor y Mis anuncios enlazan a `/precios?audience=...` con la audiencia del plan; `Pricing` abre la pestana solicitada y resalta el plan recomendado.
- Idioma: plantillas publicas, auth, panel y componentes compartidos en espanol; el selector ES/EN del detalle publico se conserva; `spanish-copy.spec.ts` es lista blanca de textos ingleses conocidos.
- CI: `.github/workflows/ci.yml` dispara en push a `main`, `develop`, `master` y `DEV` y en pull_request, sin cambiar Node 22 ni Angular 21.2.18.

## Ajustes de perfil, catalogo y panel (2026-12-23)

- `profile.contactInstructions` se persiste en `profile` (V43), se valida a 300 caracteres y se expone en el perfil propio y en el detalle publico; el texto se muestra con saltos de linea y se guarda recortado (vacio -> null).
- `ads_new_days` pasa a `app_setting` (V44) editable desde admin; `PublicAdService` lo lee con fallback a `app.ads.new-days` y lo limita a 1..365 dias para calcular `newAd`.
- `PanelShell` muestra el acceso a soporte por WhatsApp (`support_whatsapp`) en sidebar y header movil, compartido por cuentas independiente y agencia.
- El sello de video se renombra a "Video revisado"; `spring.servlet.multipart.max-file-size` por defecto sube a 15MB para permitir videos de hasta `VIDEO_MAX_BYTES`.

## Separacion vitrina de anuncio y ficha publica del perfil (2026-12-23)

- El detalle del anuncio mantiene solo el contenido del anuncio y sus `ad.photos` seleccionadas; muestra el `profileAlias` como enlace clickeable a `/perfil/:profileId` y conserva el rediseño oscuro/dorado (hero, galeria del anuncio, bloques, CTA sticky movil, ES/EN). El alias se usa en SEO/JSON-LD sin reemplazar el titulo del anuncio.
- Nueva ficha publica `/perfil/:id` respaldada por `PublicProfileShowcaseDto`/`PublicProfileShowcaseController`; muestra todos los datos publicos seguros del perfil y todas sus fotos aprobadas/publicas (maximo vigente 10) en grilla + lightbox, con video revisado. Solo es publica si existe al menos un anuncio ACTIVE publico.
- El evento `GALLERY_OPEN` se registra en ambos lightbox: anuncio (`listings/{id}/gallery-view`) y perfil (`profiles/{id}/showcase/gallery-view`), una vez por sesion.
- La creacion/duplicacion de anuncios valida alias publico obligatorio del perfil. No se implementaron historias 24h ni listado de otros anuncios del mismo perfil (fase 2).

## Ajustes UX de la vitrina publica (2026-12-23)

- `PublicProfileShowcaseController` agrega `GET /{profileId}/showcase/contact`; `PublicAdService.recordProfileContact` valida que el perfil sea publico y redirige con el registro de clic existente usando su primer anuncio ACTIVE publico.
- El frontend oculta el pais cuando coincide con `default_country`, evita el sello de edad redundante cuando hay `IDENTITY_VERIFIED`, aplica tokens dorados a botones outlined/text y, en el detalle del anuncio, reutiliza la portada como tile de Galeria cuando es la unica foto.

## Zonas visibles y catalogo adaptativo (2026-12-23)

- `Zone.active` decide que zonas existen para el sitio publico y los formularios. Admin > Zonas / Barrios muestra todas con su conteo publico y switch de visibilidad (sin crear/borrar zonas).
- Con una sola zona activa, `/profiles` usa el hero/SEO de esa zona, aplica el filtro `zone` automaticamente y muestra un unico chip contextual sin "Todas las zonas". Con 2+ zonas activas pasa a modo directorio con hero `directory_*` y selector de zonas + "Todas las zonas". Rutas de zona inactiva redirigen a `/profiles`.
- `ZoneApiService` consulta `/api/public/zones` sin cachear; `AdEditor` usa esa lista para el campo "Zona del anuncio" (no se agregan campos al perfil). Anuncios existentes en zona oculta muestran la opcion deshabilitada y bloquean guardar hasta elegir una activa.
- Migracion V45 activa solo `el-poblado` para el lanzamiento.
