import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const urgentReport = {
  id: 1,
  profileId: 1,
  adId: 55,
  profileName: 'Sofia',
  reporterEmail: null,
  reason: 'Menor de edad',
  details: 'El perfil dice tener 17 años en la descripción.',
  urgent: true,
  ageMinutes: 5,
  status: 'PENDING',
  createdAt: '2026-12-28T09:00:00Z',
  reviewedAt: null,
  reviewedBy: null,
};

test.describe('Admin - Reportes', () => {
  test('muestra urgencia y antigüedad y permite ocultar el perfil con motivo', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    let patchBody: Record<string, unknown> | null = null;
    let reviewed = false;
    await page.route('**/api/admin/reports**', async (route) => {
      if (route.request().method() === 'PATCH') {
        patchBody = route.request().postDataJSON() as Record<string, unknown>;
        reviewed = true;
        return json(route, { ...urgentReport, status: 'REVIEWED' });
      }
      return json(route, [{ ...urgentReport, status: reviewed ? 'REVIEWED' : 'PENDING' }]);
    });

    await page.goto('/admin/reports');

    await expect(page.getByRole('heading', { name: 'Reportes' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('Urgente · menor de edad')).toBeVisible();
    await expect(page.getByText(/Hace 5 min/)).toBeVisible();
    await expect(page.getByText('Anuncio #55')).toBeVisible();
    await expect(page.getByText('El perfil dice tener 17 años en la descripción.')).toBeVisible();

    await page.getByRole('button', { name: 'Ocultar perfil' }).click();
    const dialog = page.getByRole('dialog');
    await dialog
      .getByLabel('Motivo de la baja (visible para el anunciante)')
      .fill('Riesgo para menores');
    await dialog.getByRole('button', { name: 'Ocultar perfil' }).click();

    await expect
      .poll(() => patchBody)
      .toEqual({ status: 'REVIEWED', hideProfile: true, note: 'Riesgo para menores' });
    await expect(
      page.getByText('Reporte revisado y perfil ocultado.'),
    ).toBeVisible();
    await expect(page.getByText('Revisado', { exact: true })).toBeVisible();
  });
});
