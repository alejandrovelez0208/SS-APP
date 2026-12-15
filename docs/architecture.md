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
