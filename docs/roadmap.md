# SS-App Ã¢â‚¬â€ Roadmap por fases

## Fase 0 Ã¢â‚¬â€ Base documental Ã¢Å“â€¦

- `docs/architecture.md`, `docs/api-map.md`, ADRs.
- Decisiones: sin persistir documentos, freemium, zonas Tier 1, local.

## Fase 1 Ã¢â‚¬â€ Medir y estructurar Ã¢Å“â€¦

- SEO tÃƒÂ©cnico: robots absoluto, sitemap, noindex.
- Contacto medible: `VIEW` / `CONTACT_CLICK` con hash de IP.
- Zonas y slugs: tabla `zone`, `profile_slug`, `zone_slug`, rutas canÃƒÂ³nicas.
- Selector de zona en el panel.

## Fase 1.5 Ã¢â‚¬â€ Capa de zona (diseÃƒÂ±o) Ã¢Å“â€¦

- Home por defecto en El Poblado y selector de zona visible.
- PÃƒÂ¡gina de zona con H1 local, intro SEO, FAQs y enlaces internos.
- Breadcrumb y badge de zona en el detalle.
- Zonas ocultas hasta Ã¢â€°Â¥5 perfiles.
- EstÃƒÂ©tica boutique: oscuro + dorado, profundidad, mobile-first.

## Fase 2 Ã¢â‚¬â€ MonetizaciÃƒÂ³n Ã¢Å“â€¦

- Ã¢Å“â€¦ Tabla `plan` (Free, Pro, Agency 3/8) y valores leÃƒÂ­dos desde datos.
- Ã¢Å“â€¦ Packs de crÃƒÂ©ditos y saldo por cuenta.
- Ã¢Å“â€¦ Boosts con crÃƒÂ©ditos y orden por destacado en el catÃƒÂ¡logo.
- Ã¢Å“â€¦ Admin: ajustar precio de plan y otorgar crÃƒÂ©ditos.
- Ã¢Å“â€¦ Ãƒâ€œrdenes de pago manuales con comprobante privado y aprobaciÃƒÂ³n admin.
- Ã¢Å“â€¦ GarantÃƒÂ­a de contactos (10 clics / 30 dÃƒÂ­as Ã¢â€ â€™ 3 crÃƒÂ©ditos).
- Ã¢Å“â€¦ UI del panel para crÃƒÂ©ditos, compra y boosts.
- Ã¢ÂÂ³ UI admin de ÃƒÂ³rdenes de pago (hoy vÃƒÂ­a API).
- Ã¢ÂÂ³ Cobro real: requiere RUT o persona natural.

## Fase 3 Ã¢â‚¬â€ Privacidad y verificaciÃƒÂ³n (en progreso)

- Ã¢Å“â€¦ `verification_level` por perfil: `NONE`, `AGE_VERIFIED`, `IDENTITY_VERIFIED`.
- Ã¢Å“â€¦ Badge visible de verificaciÃƒÂ³n en el detalle.
- Ã¢Å“â€¦ Aprobar Didit o manual marca `IDENTITY_VERIFIED`; rechazar o revocar vuelve a `NONE`.
- Ã¢Å“â€¦ Regla de publicaciÃƒÂ³n basada en nivel.
- Ã¢Å“â€¦ Dejar de persistir documentos (P0-6).
- Ã¢ÂÂ³ EstimaciÃƒÂ³n de edad con umbral 23/22.

## Fase 4 Ã¢â‚¬â€ Renderizado y SEO

- Prerender de zonas y guÃƒÂ­as.
- SSR de perfiles cuando exista hosting.
- 301 reales.

## Fase 5 Ã¢â‚¬â€ Post validaciÃƒÂ³n

- BÃƒÂºsqueda geogrÃƒÂ¡fica, CDN de imÃƒÂ¡genes, analÃƒÂ­tica, guÃƒÂ­as, tarjetas, onboarding.

## Fases 5-7 implementadas (2026-12-15)

- RF-01..RF-26 (P0 y P1) implementados sobre profile/ad Fase 1.
- Migraciones V25..V32 aplicadas.
- E2E Playwright ampliado a 17 pruebas (perfil publico, Mi anuncio, videos, disponibilidad).
- Pendiente: tabla ad Fase 2 (solo si agencias lo piden), cobro real (RUT), despliegue SSR y rotacion de llaves R2.
