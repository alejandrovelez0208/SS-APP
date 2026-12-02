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

### Verification

- `npx tsc -p tsconfig.app.json --noEmit`
- `npm run build`
- `npx ng test --watch=false` → 52 tests / 35 files
- `npm run e2e` → 11 tests

### Useful commands

```bash
npm install
npm start          # http://localhost:4200
npm test
npm run e2e
```

## Changelog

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