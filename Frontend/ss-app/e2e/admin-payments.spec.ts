import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const pendingOrders = [
  {
    id: 5,
    accountId: 10,
    accountEmail: 'anunciante@test.com',
    credits: 5,
    amountCop: 50000,
    status: 'PENDING',
    method: 'TRANSFER',
    note: 'Transferencia Nequi',
    orderType: 'CREDIT_PACK',
    planCode: null,
    periodMonths: 1,
    rejectionReason: null,
    createdAt: '2026-12-28T09:00:00Z',
    reviewedAt: null,
    reviewedBy: null,
    hasProof: true,
  },
  {
    id: 6,
    accountId: 11,
    accountEmail: 'agencia@test.com',
    credits: 0,
    amountCop: 129000,
    status: 'PENDING',
    method: 'TRANSFER',
    note: null,
    orderType: 'PLAN',
    planCode: 'AGENCY_3',
    periodMonths: 1,
    rejectionReason: null,
    createdAt: '2026-12-28T09:30:00Z',
    reviewedAt: null,
    reviewedBy: null,
    hasProof: true,
  },
];

test.describe('Admin - Pedidos de pago', () => {
  test('aprueba créditos y rechaza un plan con motivo', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route('**/api/admin/plans', (route) => json(route, []));
    const decisions: Array<{ id: string; body: Record<string, unknown> }> = [];
    await page.route('**/api/admin/payment-orders**', async (route) => {
      const url = route.request().url();
      const match = url.match(/payment-orders\/(\d+)(?:\?|$)/);
      if (route.request().method() === 'PATCH' && match) {
        const body = route.request().postDataJSON() as Record<string, unknown>;
        decisions.push({ id: match[1], body });
        return json(route, { ...pendingOrders[0], status: body['approved'] ? 'APPROVED' : 'REJECTED' });
      }
      return json(route, pendingOrders);
    });

    await page.goto('/admin/payments');

    await expect(page.getByRole('heading', { name: 'Pedidos de pago' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('5 créditos')).toBeVisible();
    await expect(page.getByText('Plan AGENCY_3 · 1 mes(es)')).toBeVisible();

    const creditsRow = page.locator('tr').filter({ hasText: 'anunciante@test.com' });
    await creditsRow.getByRole('button', { name: 'Aprobar' }).click();
    await expect.poll(() => decisions[0]).toEqual({ id: '5', body: { approved: true } });
    await expect(page.getByText('Créditos acreditados.')).toBeVisible();

    const planRow = page.locator('tr').filter({ hasText: 'agencia@test.com' });
    await planRow.getByRole('button', { name: 'Rechazar' }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Motivo del rechazo').fill('Comprobante ilegible');
    await dialog.getByRole('button', { name: 'Rechazar pedido' }).click();
    await expect
      .poll(() => decisions[1])
      .toEqual({ id: '6', body: { approved: false, note: 'Comprobante ilegible' } });
    await expect(page.getByText('Pedido rechazado.')).toBeVisible();
  });
});
