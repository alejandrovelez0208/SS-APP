import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const zones = [
  {
    id: 1,
    slug: 'el-poblado',
    name: 'El Poblado',
    city: 'Medellín',
    citySlug: 'medellin',
    active: true,
    seoTitle: 'Acompañantes en El Poblado',
    seoDescription: 'Perfiles en El Poblado',
    introText: 'Intro El Poblado',
    profileCount: 12,
  },
  {
    id: 2,
    slug: 'laureles-estadio',
    name: 'Laureles - Estadio',
    city: 'Medellín',
    citySlug: 'medellin',
    active: false,
    seoTitle: 'Acompañantes en Laureles',
    seoDescription: 'Perfiles en Laureles',
    introText: 'Intro Laureles',
    profileCount: 0,
  },
];

test.describe('Admin - Zonas / Barrios', () => {
  test('muestra y oculta una zona desde el panel', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route(`${API}/admin/zones`, (route) => json(route, zones));
    let patchedBody: Record<string, unknown> | null = null;
    await page.route(`${API}/admin/zones/2/active`, async (route) => {
      patchedBody = route.request().postDataJSON() as Record<string, unknown>;
      await json(route, { ...zones[1], active: !!patchedBody?.['active'] });
    });

    await page.goto('/admin/zones');

    await expect(page.getByRole('heading', { name: 'Zonas / Barrios' })).toBeVisible({
      timeout: 15000,
    });
    const laurelesRow = page.locator('tr').filter({ hasText: 'Laureles - Estadio' });
    await expect(laurelesRow.getByText('Oculto')).toBeVisible();

    await laurelesRow.getByRole('button', { name: 'Mostrar en el sitio' }).click();

    await expect.poll(() => patchedBody?.['active']).toBe(true);
    await expect(laurelesRow.getByText('Visible')).toBeVisible();
    await expect(
      page.getByText('Zona "Laureles - Estadio" visible en el sitio.'),
    ).toBeVisible();
    await expect(laurelesRow.getByRole('button', { name: 'Ocultar del sitio' })).toBeVisible();
  });

  test('muestra el error si intenta ocultar la última zona activa', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route(`${API}/admin/zones`, (route) => json(route, zones));
    await page.route(`${API}/admin/zones/1/active`, (route) =>
      json(route, { error: 'Debe quedar al menos una zona visible en el sitio' }, 409),
    );

    await page.goto('/admin/zones');

    const pobladoRow = page.locator('tr').filter({ hasText: 'El Poblado' });
    await pobladoRow.getByRole('button', { name: 'Ocultar del sitio' }).click();

    await expect(
      page.getByText('Debe quedar al menos una zona visible en el sitio'),
    ).toBeVisible();
    await expect(pobladoRow.getByText('Visible')).toBeVisible();
  });
});
