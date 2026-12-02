# API map

Contrato resumido de la API de SS-App. La fuente interactiva es OpenAPI:
en desarrollo (`SPRING_PROFILES_ACTIVE=dev`) está disponible en
`/v3/api-docs` y Swagger UI en `/swagger-ui.html`.

## Autenticación

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/auth/signup` | Público | Registro de cuenta. |
| POST | `/api/auth/login` | Público | Login; exige email verificado. |
| GET | `/api/auth/validate-email` | Público | Comprueba si un email está disponible. |
| GET | `/api/auth/verify-email?token=` | Público | Verifica el email. |
| POST | `/api/auth/resend-verification` | Público | Reenvía la verificación. |
| POST | `/api/auth/forgot-password` | Público | Solicita el reset de contraseña. |
| POST | `/api/auth/reset-password` | Público | Cambia la contraseña con token. |
| POST | `/api/auth/refresh` | Público | Rota el refresh token. |
| POST | `/api/auth/logout` | Público | Revoca el refresh token. |
| GET | `/api/auth/current-user` | Autenticado | Usuario de la sesión. |

## Perfiles del usuario

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/profiles/me` | Autenticado | Perfil propio. |
| PUT | `/api/profiles/me` | Autenticado | Actualiza el perfil propio. |
| POST | `/api/profiles/me/photos` | Autenticado | Sube una foto. |
| PATCH | `/api/profiles/me/photos/{id}/cover` | Autenticado | Marca la foto de portada. |
| DELETE | `/api/profiles/me/photos/{id}` | Autenticado | Elimina una foto. |

## Catálogo público

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/public/profiles` | Público | Lista perfiles activos y verificados. Filtros: `search`, `city`, `gender`, `serviceId`, `modalityId`, `page`, `size`. |
| GET | `/api/public/profiles/{id}` | Público | Detalle público de un perfil. |
| GET | `/api/catalogs` | Público | Catálogos activos. |
| GET | `/api/images/{key}` | Público | Imagen almacenada. |

## Administración

Todas las rutas requieren rol `ADMIN`.

| Método | Ruta | Descripción |
| --- | --- | --- |
| GET | `/api/admin/profiles` | Listado histórico (compatibilidad). |
| GET | `/api/admin/profiles/page` | Listado paginado con filtros y métricas. |
| GET | `/api/admin/profiles/{id}` | Detalle de perfil. |
| PATCH | `/api/admin/profiles/{id}/status` | Cambia el estado con motivo y auditoría. |
| GET | `/api/admin/profiles/{id}/status-history` | Historial de cambios de estado. |
| PATCH | `/api/admin/profiles/bulk-status` | Cambio de estado masivo. |
| GET | `/api/admin/photos?status=PENDING` | Fotos pendientes de moderación. |
| PATCH | `/api/admin/photos/{id}/moderation` | Aprueba o rechaza una foto. |
| GET/POST/PATCH | `/api/users/**` | Gestión de usuarios. |

## Autenticación OpenAPI

El esquema `bearerAuth` es HTTP Bearer con JWT. En Swagger UI usa el botón
**Authorize** e introduce el access token devuelto por `/api/auth/login`.
Swagger está deshabilitado por defecto y se habilita con `OPENAPI_ENABLED=true`
o con el perfil `dev`; no debe exponerse públicamente en producción.
