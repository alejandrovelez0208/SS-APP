import { expect, test } from './fixtures/test';
import {
  json,
  mockApiFallback,
  publicProfilePage,
} from './fixtures/api';

const API = 'http://localhost:8080/api';

const elPobladoZone = {
  id: 1,
  slug: 'el-poblado',
  name: 'El Poblado',
  city: 'Medellín',
  citySlug: 'medellin',
  seoTitle: 'Acompañantes verificadas en El Poblado | SweetScort',
  seoDescription: 'Perfiles verificados en El Poblado, Medellín.',
  introText: 'Directorio de perfiles verificados en El Poblado, Medellín.',
  profileCount: 1,
};

const laurelesZone = {
  id: 2,
  slug: 'laureles-estadio',
  name: 'Laureles - Estadio',
  city: 'Medellín',
  citySlug: 'medellin',
  seoTitle: 'Acompañantes verificadas en Laureles - Estadio',
  seoDescription: 'Perfiles verificados en Laureles - Estadio.',
  introText: 'Directorio de perfiles verificados en Laureles - Estadio.',
  profileCount: 0,
};

test.describe('Catálogo público', () => {
  test('lista los perfiles públicos y permite abrir el detalle', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route('**/api/public/listings/by-profile/1', (route) =>
      json(route, {
        id: 1,
        profileName: 'E2E Ava',
        headline: 'Verified independent profile',
        aboutShort: 'Short bio',
        aboutLong: 'Long bio for E2E.',
        age: 27,
        city: 'Medellín',
        country: 'Colombia',
        hairColor: 'Brown',
        heightCm: 170,
        weightKg: 58,
        orientation: 'HETEROSEXUAL',
        phoneCountryCode: '+57',
        phoneNumber: '3000000000',
        website: null,
        basicRate: 250000,
        currency: 'COP',
        availableAllDay: true,
        scheduleFrom: null,
        scheduleTo: null,
        services: ['Dinner'],
        departures: [],
        channels: ['WhatsApp'],
        modalities: ['Own place'],
        photos: [],
      }),
    );

    await page.goto('/profiles');

    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    await expect(page.getByText('E2E Ava')).toBeVisible();

    await page.getByRole('link', { name: /E2E Ava/ }).click();

    await expect(page).toHaveURL(/\/profiles\/1$/);
    await expect(page.getByRole('heading', { name: 'E2E Ava' })).toBeVisible();
    await expect(page.getByText('Long bio for E2E.')).toBeVisible();
  });

  test('ubica el buscador en la barra de filtros, oculta Ciudad y usa Inter', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');

    const filterBar = page.locator('.filter-bar');
    await expect(filterBar.getByLabel('Buscar perfiles')).toBeVisible();
    await expect(filterBar.locator('mat-form-field')).toHaveCount(4);
    await expect(page.getByLabel('Filtrar por ciudad')).toHaveCount(0);
    await expect(page.locator('.discover-header mat-form-field')).toHaveCount(0);
    const barColumns = await filterBar.evaluate(
      (element) => getComputedStyle(element).gridTemplateColumns.split(' ').length,
    );
    expect(barColumns).toBe(5);

    const fontFamilies = await filterBar.locator('.filter-field').evaluateAll((fields) =>
      fields.flatMap((field) =>
        Array.from(
          field.querySelectorAll(
            'label, .mdc-floating-label, .mat-mdc-form-field-label, input, .mat-mdc-select-value-text',
          ),
        ).map((element) => getComputedStyle(element).fontFamily),
      ),
    );
    expect(fontFamilies.length).toBeGreaterThan(0);
    for (const family of fontFamilies) {
      expect(family).toContain('Inter');
    }
  });

  test('con una sola zona activa se especializa en esa zona y filtra por ella', async ({ page }) => {
    await mockApiFallback(page);
    const listRequests: string[] = [];
    page.on('request', (request) => {
      if (request.url().includes('/api/public/listings?')) {
        listRequests.push(request.url());
      }
    });
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route(`${API}/public/zones`, (route) => json(route, [elPobladoZone]));

    await page.goto('/profiles');

    await expect(
      page.getByRole('heading', { name: 'Acompañantes verificadas en El Poblado' }),
    ).toBeVisible();
    await expect(page).toHaveTitle(/El Poblado/);
    await expect(page.getByRole('link', { name: 'Todas las zonas' })).toHaveCount(0);
    await expect(page.locator('.zone-switcher.single-zone .zone-chip')).toHaveText('El Poblado');
    await expect
      .poll(() => listRequests.some((url) => url.includes('zone=el-poblado')))
      .toBe(true);
  });

  test('con varias zonas activas muestra el directorio y el selector de zonas', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route(`${API}/public/zones`, (route) =>
      json(route, [elPobladoZone, laurelesZone]),
    );

    await page.goto('/profiles');

    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    await expect(page.getByRole('link', { name: /El Poblado/ })).toBeVisible();
    await expect(page.getByRole('link', { name: /Laureles - Estadio/ })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Todas las zonas' })).toBeVisible();
  });

  test('respeta indexable del backend para meta robots', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    let indexable = true;
    await page.route(`${API}/public/zones`, (route) =>
      json(route, [{ ...elPobladoZone, profileCount: 5, indexable }]),
    );

    await page.goto('/profiles');
    await expect(page.locator('meta[name="robots"]')).toHaveAttribute('content', 'index,follow');

    indexable = false;
    await page.goto('/profiles');
    await expect(page.locator('meta[name="robots"]')).toHaveAttribute('content', 'noindex,follow');
  });

  test('una ruta de zona oculta redirige al directorio', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route(`${API}/public/zones`, (route) => json(route, [elPobladoZone]));

    await page.goto('/medellin/laureles-estadio');

    await expect(page).toHaveURL(/\/profiles$/);
    await expect(
      page.getByRole('heading', { name: 'Acompañantes verificadas en El Poblado' }),
    ).toBeVisible();
  });

  test('una sesión vencida no bloquea el catálogo público', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/auth/current-user', (route) =>
      json(route, { error: 'Unauthorized' }, 401),
    );
    await page.route('**/api/auth/refresh', (route) =>
      json(route, { error: 'Invalid refresh token' }, 400),
    );
    await page.route('**/api/auth/logout', (route) => json(route, { message: 'ok' }));
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.addInitScript(() => {
      localStorage.setItem('ss.accessToken', 'stale-access-token');
      localStorage.setItem('ss.refreshToken', 'stale-refresh-token');
    });

    await page.goto('/profiles');

    await expect(page).toHaveURL(/\/profiles$/);
    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    await expect(page.getByText('E2E Ava')).toBeVisible();

    const storedTokens = await page.evaluate(() => ({
      access: localStorage.getItem('ss.accessToken'),
      refresh: localStorage.getItem('ss.refreshToken'),
    }));
    expect(storedTokens).toEqual({ access: null, refresh: null });
  });
});
