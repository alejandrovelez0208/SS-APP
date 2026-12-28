import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const pendingListing = {
  id: 7,
  profileId: 1,
  title: 'Aviso pendiente de revisión',
  slug: 'aviso-pendiente',
  status: 'PENDING_REVIEW',
  city: 'Medellín',
  zoneSlug: 'el-poblado',
  moderationReason: null,
  updatedAt: '2026-12-15T10:00:00Z',
  coverUrl: '/uploads/e2e-ava.jpg',
};

test.describe('Admin - Anuncios en revisión (HU-01)', () => {
  test.beforeEach(async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route(`${API}/admin/listings?status=PENDING_REVIEW`, (route) =>
      json(route, [pendingListing]),
    );
  });

  test('aprueba un anuncio pendiente desde el panel admin', async ({ page }) => {
    await page.route(`${API}/admin/listings/7/approve`, (route) =>
      json(route, { ...pendingListing, status: 'ACTIVE' }),
    );

    await page.goto('/admin/listings');

    await expect(page.getByRole('heading', { name: 'Anuncios en revisión' })).toBeVisible();
    await expect(page.locator('.nav-count')).toHaveText('1');
    await expect(page.getByText('Aviso pendiente de revisión')).toBeVisible();

    await page.getByRole('button', { name: 'Aprobar' }).click();

    await expect(page.getByText('Anuncio aprobado y publicado.')).toBeVisible();
    await expect(page.getByText('Aviso pendiente de revisión')).toHaveCount(0);
  });

  test('rechaza un anuncio pendiente con motivo', async ({ page }) => {
    let rejectedReason = '';
    await page.route(`${API}/admin/listings/7/reject`, async (route) => {
      rejectedReason = (route.request().postDataJSON() as { reason?: string }).reason ?? '';
      await json(route, {
        ...pendingListing,
        status: 'REJECTED',
        moderationReason: rejectedReason,
      });
    });
    await page.goto('/admin/listings');
    await page.getByRole('button', { name: 'Rechazar' }).click();

    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Motivo del rechazo').fill('Fotos borrosas');
    await dialog.getByRole('button', { name: 'Rechazar anuncio' }).click();

    await expect(page.getByText('Anuncio rechazado.')).toBeVisible();
    await expect(page.getByText('Aviso pendiente de revisión')).toHaveCount(0);
    expect(rejectedReason).toBe('Fotos borrosas');
  });
});
