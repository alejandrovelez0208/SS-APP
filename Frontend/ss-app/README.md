# SS-App Frontend

Angular client for SS-App: authentication, user panel, admin panel and public profile catalog.

## Latest changes (02-12-2026)

- Admin profiles: list, detail, filters, server-side pagination, status actions and status history.
- Photo moderation page (`/admin/photos`) and bulk profile actions with per-profile results.
- Public catalog (`/profiles`) and public profile detail (`/profiles/:id`) with search, city and gender filters.
- Email verification, forgot-password and reset-password routes.
- Production environment configuration with file replacements.
- DTOs and view models split into dedicated files; shared status model and mapper/state tests.
- Playwright E2E suite for auth, public catalog, admin moderation and accessibility.
- Accessibility and responsive fixes: skip link, global focus-visible, reduced motion, keyboard-operable signup cards and 360px layout.
- Admin catalogs and accounts now use server-side pagination and filters.

### Verification

- `npx tsc -p tsconfig.app.json --noEmit`
- `npm run build`
- `npx ng test --watch=false` → 53 tests / 35 files
- `npm run e2e` → 11 tests

### Useful commands

```bash
npm install
npm start          # http://localhost:4200
npm test
npm run e2e
```

## Changelog

**03-12-2026**: Admin catalogs and accounts switched to server-side pagination and filters.
**03-12-2026**: Admin profile detail now approves or rejects verification and shows its history.
**03-12-2026**: Public catalog adds service and modality filters.
**03-12-2026**: Settings now deletes the account through the API and persists notification preferences.
**03-12-2026**: Member signup completed: preferences, optional avatar, verification redirect and catalog landing.
**03-12-2026**: Signup selector simplified to Independent/Agency; member flow kept behind a feature flag.
**03-12-2026**: Escort signup now ends by clearing the temporary session and redirecting to login with an email verification notice.
**03-12-2026**: Agency “New profile” action hidden behind a feature flag until multi-profile management is complete.
**03-12-2026**: Password minimum raised to 8 characters and production API URL switched to same-origin `/api/`.
**03-12-2026**: Frontend Dockerfile and nginx SPA/API proxy configuration added.
**03-12-2026**: Admin profiles export CSV button added.
**03-12-2026**: Public catalog and profile detail now set dynamic title and meta description.
**03-12-2026**: JSON-LD structured data, robots.txt and 18+ landing gate added.
**03-12-2026**: Discovery home redesigned with infinite scroll, local favorites, richer cards and placeholder images.
**03-12-2026**: Demo profiles with `model-1..5.png` added behind the development-only `demoProfiles` flag.
**03-12-2026**: Root `/` now opens the discovery home; landing moved to `/welcome` and age gate made global.
**03-12-2026**: Subscription plans, account subscriptions and profile limits added; settings shows the current plan.
**04-12-2026**: Moderator-aware admin shell, reports page and legal consent banner added.
**07-12-2026**: Shared change-password form added for panel (Independent/Agency) and admin/moderator settings.
**07-12-2026**: Public report/block actions, real legal copy and profile text moderation added.
**07-12-2026**: Agency multi-profile UI completed with per-profile editing, photos and status.
**07-12-2026**: Admin moderation audit page added with filters and pagination.
**07-12-2026**: Admin verification queue added with document previews, approve, reject and escalate actions.
**07-12-2026**: Panel privacy tab (consent revocation, transfer requests) and admin transfers page added.
**07-12-2026**: Verification wizard in the panel and "Studio" account label added; signup E2E updated.
**07-12-2026**: "Verify with Didit" button added to the verification wizard; redirects to the hosted flow.
**07-12-2026**: "Refresh status" button added for pending Didit requests; age-verified indicator in history.
**09-12-2026**: Zone routes, canonical profile URLs, WhatsApp contact button with click tracking and noindex for filtered listings.
**09-12-2026**: Zone layer UI: home defaults to El Poblado, zone switcher, zone hero, breadcrumbs and zone assignment in the panel.
**09-12-2026**: Panel boosts page: credit balance, pack and plan info, boost purchase and history.
**09-12-2026**: Panel credit purchase: pack selection, proof upload and order status.
**09-12-2026**: Verification badge on public profile detail based on `verificationLevel`.
**09-12-2026**: Quick age check in the verification panel (selfie, pass or escalate).
**09-12-2026**: "Fotos verificadas" badge on public profile detail.
**09-12-2026**: Fixed profile save ignoring the selected zone.
**09-12-2026**: Visibility readiness card in the profile panel (why it is not public and what is missing).
**14-12-2026**: SSR and prerender: zones/welcome/terms/privacy prerendered; profiles SSR; panel/admin client-only; 301 middleware; browser API guards.
**14-12-2026**: SSR Node server proxies `/api` to the backend; multi-stage Dockerfile for Node runtime.

## SSR

```bash
# 1. Backend corriendo en http://localhost:8080 (el prerender lo consulta)
# 2. Build con prerender
npm run build
# 3. Servidor SSR + proxy /api
npm run serve:ssr:ss-app
# http://localhost:4000
```

Variables:

- `PORT`: puerto del servidor Node (4000).
- `API_INTERNAL_URL`: backend para SSR y proxy `/api` (default `http://localhost:8080`).
- En producción, añadir el dominio a `security.allowedHosts` en `angular.json`.

Docker:

```bash
docker build --build-arg API_INTERNAL_URL=https://api.tu-dominio.com -t ss-app .
docker run -p 4000:4000 -e API_INTERNAL_URL=https://api.tu-dominio.com ss-app
```
**02-12-2026**: Admin profiles view implemented with list, detail, filters and server-side pagination.
**02-12-2026**: Profile status actions connected to the API; loading, error, 404 and stale-request handling added.
**02-12-2026**: Email verification and reset password routes implemented.
**02-12-2026**: Production environment configuration added for the frontend.
**02-12-2026**: Profile modalities, measurement validation and save-error feedback added.
**02-12-2026**: Profile photo upload, removal and cover selection implemented.
**02-12-2026**: Admin profile DTOs and view models separated; shared status model, helper actions and tests added.
**02-12-2026**: Admin status history, photo moderation and bulk profile actions added.
**02-12-2026**: Public profile listing and detail pages added, with search, city and gender filters.
**02-12-2026**: Playwright end-to-end suite added for auth, public catalog, admin moderation and accessibility at 360px.
**02-12-2026**: Global focus-visible styles, skip link, reduced-motion support and keyboard-operable signup cards added.
**24-nov*2026**: Endpoints, controllers and services is being implemented.
**11-18*2026**: Endpoints and contracts is implemented.
**11-12*2026**: Logic status enabled is being implemented.
**11-10*2026**: Communication was established between the profile API and the catalog API.
**11-09*2026**: Feat: Panel is implemented
**11-07*2026**: Catalog items is being implemented
**11-06*2026**: Pannel admin is being implemented
**11-06*2026**: Fronted code is being refactored
**11-06*2026**: Styles is modified.
**05-20*2026**: Bugs are being fixed
**05-20*2026**: Title is being refactored.
**05-19*2026**: Agency dasboard is implemented.
**05-17*2026**: Escort field component is being refactorFed.
**05-10*2026**: Step 7 adding photos is being implemented.
**05-10*2026**: Sign Up is being refactored.
**29-09*2026**: Basic rate and departures is being implemented.
**29-09*2026**: Code is being refactored.
**16-09*2026**: SubTypes name is being implemented.
**15-09*2026**: independent-scrot component is refactored
**10-09*2026**: The HTML and TypeScript code for the dropdown items is refactored.
**10-09*2026**: New fields are being implemented.
**09-09*2026**: New fields are added.
**08-09*2026**: Changes are being made to the fields.
**08-09*2026**: Adjustments are being made to the CSS.
**08-09*2026**: Applications fields is created.
**08-09*2026**: New fields is created.
**08-09*2026**: Validation are being implemented.
**08-09*2026**: Nationality logic is added.
**07-09*2026**: Changes are implemented en Credentials.
**07-09*2026**: Changes are implemented.
**06-09*2026**: New components are created.
**05-09*2026**: New components are created if sign In is refactored.
**04-09*2026**: Changes are made to the typography.
**19-08*2026**: Implemente logig buttons in signIn.
**07-08*2026**: Added account logic.
**30-07*2026**: The login Page and signUp is created.
**28-07*2026**: Landing Page is implemented.
## Variables de entorno / configuracion reciente

- SUPPORT_WHATSAPP, BRAND_NAME, WHATSAPP_MESSAGE_TEMPLATE
- AVAILABLE_NOW_TTL_MINUTES, ANALYTICS_PERIOD_DAYS, BENCHMARK_MIN_PROFILES
- VIDEO_MAX_BYTES, VIDEO_MAX_DURATION_SECONDS, WEEKLY_CRON
- APP_PUBLIC_URL (URL publica para enlaces y sitemap)
