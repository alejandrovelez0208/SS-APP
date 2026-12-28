import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const activeTakedown = {
  id: 3,
  entityType: 'PROFILE',
  entityId: 1,
  accountId: 10,
  action: 'HIDE',
  previousStatus: 'ACTIVE',
  snapshotJson: '{"profileId":1,"profileName":"E2E Ava"}',
  internalNote: 'Riesgo para menores',
  userReason: 'Riesgo para menores',
  actor: adminUser.email,
  createdAt: '2026-12-28T09:00:00Z',
  restoredAt: null,
  restoredBy: null,
};

const restoredTakedown = {
  ...activeTakedown,
  id: 2,
  userReason: null,
  restoredAt: '2026-12-28T10:00:00Z',
  restoredBy: adminUser.email,
};

test.describe('Admin - Bajas y recuperación', () => {
  test('lista bajas con snapshot y restaura una publicación', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    let restoredId = '';
    await page.route('**/api/admin/takedowns**', async (route) => {
      const url = route.request().url();
      const match = url.match(/takedowns\/(\d+)\/restore/);
      if (route.request().method() === 'POST' && match) {
        restoredId = match[1];
        return json(route, {
          ...activeTakedown,
          restoredAt: '2026-12-28T11:00:00Z',
          restoredBy: adminUser.email,
        });
      }
      return json(route, [activeTakedown, restoredTakedown]);
    });

    await page.goto('/admin/takedowns');

    await expect(page.getByRole('heading', { name: 'Bajas y recuperación' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('Motivo visible: Riesgo para menores')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Restaurar publicación' })).toHaveCount(1);

    await page.getByText('Ver snapshot').first().click();
    await expect(page.locator('.takedown-item').first().locator('pre')).toContainText(
      '"profileName":"E2E Ava"',
    );

    await page.getByRole('button', { name: 'Restaurar publicación' }).click();
    const confirm = page.getByRole('dialog');
    await expect(confirm.getByText('Restaurar publicación')).toBeVisible();
    await confirm.getByRole('button', { name: 'Restaurar' }).click();

    await expect(page.getByText('Publicación restaurada.')).toBeVisible();
    expect(restoredId).toBe('3');
    await expect(page.getByRole('button', { name: 'Restaurar publicación' })).toHaveCount(0);
  });
});
