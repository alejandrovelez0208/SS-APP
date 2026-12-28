import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const plans = [
  {
    code: 'FREE',
    name: 'Free',
    priceCop: 0,
    maxProfiles: 3,
    includedBoosts: 0,
    maxPhotos: 3,
    analytics: false,
    features: 'Edad verificada',
    benefits: ['Edad verificada'],
    featured: false,
    ctaLabel: 'Empezar gratis',
    ctaRoute: '/signup',
    active: true,
    audience: 'INDEPENDENT',
  },
  {
    code: 'PRO',
    name: 'Pro',
    priceCop: 69000,
    maxProfiles: 3,
    includedBoosts: 2,
    maxPhotos: 12,
    analytics: true,
    features: 'Sello de identidad, garantía de contactos',
    benefits: ['Sello de identidad', 'Garantía de contactos'],
    featured: true,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    active: true,
    audience: 'INDEPENDENT',
  },
  {
    code: 'AGENCY_3',
    name: 'Agency 3',
    priceCop: 149000,
    maxProfiles: 6,
    includedBoosts: 4,
    maxPhotos: 12,
    analytics: true,
    features: 'Panel de agencia',
    benefits: ['Panel de agencia'],
    featured: false,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    active: true,
    audience: 'AGENCY',
  },
  {
    code: 'AGENCY_8',
    name: 'Agency 8',
    priceCop: 299000,
    maxProfiles: 12,
    includedBoosts: 12,
    maxPhotos: 12,
    analytics: true,
    features: 'Soporte prioritario',
    benefits: ['Soporte prioritario'],
    featured: false,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    active: true,
    audience: 'AGENCY',
  },
];

async function mockPricing(
  page: Parameters<typeof mockApiFallback>[0],
  user: (typeof memberUser & { accountType: string }) | null = null,
): Promise<void> {
  await mockApiFallback(page);
  if (user) {
    await seedSession(page, user);
    await page.route(`${API}/auth/current-user`, (route) => json(route, user));
  }
  await page.route(`${API}/public/plans**`, (route) => json(route, plans));
}

test.describe('Planes públicos', () => {
  test('visitante alterna entre planes de independientes y agencias', async ({ page }) => {
    await mockPricing(page);

    await page.goto('/precios');

    await expect(page.getByRole('heading', { name: 'Planes para independientes' })).toBeVisible();
    await expect(page.locator('.plan-card h2')).toHaveText(['Free', 'Pro']);
    await expect(page.locator('.audience-switch')).toBeVisible();

    await page.getByRole('tab', { name: /Agencias/ }).click();

    await expect(page.getByRole('heading', { name: 'Planes para agencias' })).toBeVisible();
    await expect(page.locator('.plan-card h2')).toHaveText(['Agency 3', 'Agency 8']);
    await expect(page.getByText('Free', { exact: true })).toHaveCount(0);
    await expect(page.getByText('Pro', { exact: true })).toHaveCount(0);
  });

  test('un visitante conserva el CTA original de registro o panel', async ({ page }) => {
    await mockPricing(page);

    await page.goto('/precios');

    const freeCard = page.locator('.plan-card').filter({ hasText: 'Free' });
    const proCard = page.locator('.plan-card').filter({ hasText: 'Pro' });
    await expect(freeCard.locator('a.plan-action')).toHaveText('Empezar gratis');
    await expect(freeCard.locator('a.plan-action')).toHaveAttribute('href', '/signup');
    await expect(proCard.locator('a.plan-action')).toHaveText('Elegir plan');
    await expect(proCard.locator('a.plan-action')).toHaveAttribute('href', '/panel/anuncios');
  });

  test('un independiente autenticado solo ve planes de independiente', async ({ page }) => {
    await mockPricing(page, memberUser);

    await page.goto('/precios');

    await expect(page.getByRole('heading', { name: 'Planes para independientes' })).toBeVisible();
    await expect(page.locator('.plan-card h2')).toHaveText(['Free', 'Pro']);
    await expect(page.locator('.audience-switch')).toHaveCount(0);
    await expect(page.getByText('Agency 3', { exact: true })).toHaveCount(0);

    const freeCard = page.locator('.plan-card').filter({ hasText: 'Free' });
    const proCard = page.locator('.plan-card').filter({ hasText: 'Pro' });
    await expect(freeCard.locator('a.plan-action')).toHaveText('Empezar gratis');
    await expect(proCard.locator('a.plan-action')).toHaveText('Comprar plan');
    await expect(proCard.locator('a.plan-action')).toHaveAttribute(
      'href',
      '/panel/plan?plan=PRO',
    );
  });

  test('una agencia autenticada solo ve planes de agencia', async ({ page }) => {
    const agencyUser = { ...memberUser, accountType: 'AGENCY' };
    await mockPricing(page, agencyUser);

    await page.goto('/precios');

    await expect(page.getByRole('heading', { name: 'Planes para agencias' })).toBeVisible();
    await expect(page.locator('.plan-card h2')).toHaveText(['Agency 3', 'Agency 8']);
    await expect(page.locator('.audience-switch')).toHaveCount(0);
    await expect(page.getByText('Free', { exact: true })).toHaveCount(0);
    await expect(page.getByText('Pro', { exact: true })).toHaveCount(0);

    const agencyCard = page.locator('.plan-card').filter({ hasText: 'Agency 3' });
    await expect(agencyCard.locator('a.plan-action')).toHaveText('Comprar plan');
    await expect(agencyCard.locator('a.plan-action')).toHaveAttribute(
      'href',
      '/panel/plan?plan=AGENCY_3',
    );
  });
});
