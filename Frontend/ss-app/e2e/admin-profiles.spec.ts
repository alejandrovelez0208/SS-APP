import { expect, test } from './fixtures/test';
import {
  adminProfileDetail,
  adminProfileSummary,
  adminUser,
  json,
  mockApiFallback,
  seedSession,
} from './fixtures/api';

const overview = {
  total: 1,
  active: 1,
  paused: 0,
  inactive: 0,
  draft: 0,
};

test.describe('AdministraciÃ³n de perfiles', () => {
  test.beforeEach(async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route('**/api/auth/current-user', (route) => json(route, adminUser));
    await page.route('**/api/admin/profiles/page?**', (route) =>
      json(route, {
        content: [adminProfileSummary],
        totalElements: 1,
        totalPages: 1,
        page: 0,
        size: 12,
        overview,
      }),
    );
    await page.route('**/api/admin/profiles/1/status-history', (route) =>
      json(route, []),
    );
    await page.route('**/api/admin/profiles/1', (route) =>
      json(route, adminProfileDetail),
    );
  });

  test('lista, abre el detalle y pausa un perfil', async ({ page }) => {
    await page.route('**/api/admin/profiles/1/status', (route) =>
      json(route, { ...adminProfileSummary, status: 'PAUSED' }),
    );

    await page.goto('/admin/profiles');

    await expect(page.getByRole('heading', { name: 'Profiles' })).toBeVisible();
    await expect(page.getByText('E2E Ava').first()).toBeVisible();

    await page.getByRole('link', { name: /E2E Ava/ }).first().click();

    await expect(page).toHaveURL(/\/admin\/profiles\/1$/);
    await expect(page.getByRole('heading', { name: 'E2E Ava' })).toBeVisible();

    await page.getByRole('button', { name: /Pause profile|Pause/ }).first().click();

    await expect(page.getByText('Profile paused.')).toBeVisible();
  });

  test('permite seleccionar perfiles y ejecutar una acciÃ³n masiva', async ({ page }) => {
    await page.route('**/api/admin/profiles/bulk-status', (route) =>
      json(route, { succeeded: [1], failed: [] }),
    );

    await page.goto('/admin/profiles');
    await page.getByRole('checkbox', { name: 'Select E2E Ava' }).first().check();

    await expect(page.getByText('1 selected')).toBeVisible();

    await page.getByRole('button', { name: 'Pause', exact: true }).click();

    await expect(page.getByText('1 profile updated.')).toBeVisible();
  });
});

