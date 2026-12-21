import { expect, test } from './fixtures/test';
import { adminUser, json, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

test.describe('Admin - Precios de planes', () => {
  test('formatea el precio COP con miles y guarda el número limpio', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));

    let savedPlanBody: Record<string, unknown> | null = null;
    let savedSettingsBody: Record<string, unknown> | null = null;
    const plan = {
      code: 'FREE',
      name: 'Free',
      priceCop: 69000,
      maxProfiles: 1,
      includedBoosts: 0,
      maxPhotos: 10,
      analytics: false,
      features: null,
      benefits: [],
      featured: false,
      ctaLabel: null,
      ctaRoute: null,
      active: true,
    };

    await page.route('**/api/admin/site/settings', async (route) => {
      if (route.request().method() === 'PUT') {
        savedSettingsBody = route.request().postDataJSON() as Record<string, unknown>;
        await json(route, savedSettingsBody);
        return;
      }
      await json(route, {
        default_country: 'Colombia',
        default_currency: 'COP',
        default_min_rate: '50000',
      });
    });
    await page.route('**/api/admin/site/legal-documents', (route) => json(route, []));
    await page.route('**/api/admin/site/ad-templates', (route) => json(route, []));
    await page.route('**/api/admin/site/boost-options', (route) => json(route, []));
    await page.route('**/api/admin/site/options', (route) => json(route, []));
    await page.route('**/api/admin/plans', (route) => json(route, [plan]));
    await page.route('**/api/admin/plans/FREE', async (route) => {
      if (route.request().method() === 'PATCH') {
        savedPlanBody = route.request().postDataJSON() as Record<string, unknown>;
        await json(route, { ...plan, ...savedPlanBody });
        return;
      }
      await route.fallback();
    });

    await page.goto('/admin/content');

    const planCard = page.locator('.item-card').filter({ hasText: 'Nombre (FREE)' });
    const priceInput = planCard
      .locator('label')
      .filter({ hasText: 'Precio COP' })
      .locator('input');
    await expect(priceInput).toHaveValue('69.000', { timeout: 15000 });

    await priceInput.fill('1234567');
    await expect(priceInput).toHaveValue('1.234.567');

    await planCard.getByRole('button', { name: 'Guardar plan' }).click();
    await expect.poll(() => savedPlanBody?.priceCop).toBe(1234567);

    const minRateInput = page
      .locator('label.field')
      .filter({ hasText: 'default_min_rate' })
      .locator('input');
    await expect(minRateInput).toHaveValue('50.000');
    await minRateInput.fill('75000');
    await expect(minRateInput).toHaveValue('75.000');

    await page.getByRole('button', { name: 'Guardar configuración' }).click();
    await expect.poll(() => savedSettingsBody?.default_min_rate).toBe('75000');
  });
});
