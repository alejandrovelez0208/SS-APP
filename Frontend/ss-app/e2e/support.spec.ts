import { expect, test } from './fixtures/test';
import {
  defaultSiteConfig,
  json,
  memberUser,
  mockApiFallback,
  seedSession,
} from './fixtures/api';

const API = 'http://localhost:8080/api';

const agencyUser = {
  ...memberUser,
  email: 'agency@ss-app.test',
  fullName: 'E2E Agency',
  accountType: 'AGENCY' as const,
};

const subscription = {
  planCode: 'FREE',
  planName: 'Free',
  status: 'ACTIVE',
  monthlyPriceCop: 0,
  maxProfiles: 3,
  includedBoosts: 0,
  startsAt: '2026-12-15T10:00:00Z',
  endsAt: null,
};

async function setupPanel(
  page: Parameters<typeof mockApiFallback>[0],
  user: typeof memberUser,
  supportWhatsapp: string,
): Promise<void> {
  await mockApiFallback(page);
  await seedSession(page, user);
  await page.route(`${API}/public/site-config`, (route) =>
    json(route, {
      ...defaultSiteConfig,
      settings: {
        ...defaultSiteConfig.settings,
        support_whatsapp: supportWhatsapp,
      },
    }),
  );
  await page.route(`${API}/auth/current-user`, (route) => json(route, user));
  await page.route(`${API}/profiles`, (route) => json(route, []));
  await page.route(`${API}/subscriptions/me`, (route) => json(route, subscription));
  await page.route(`${API}/panel/notifications/weekly`, (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: user.email }),
  );
  await page.route(`${API}/panel/listings`, (route) =>
    json(route, {
      planName: 'Free',
      activeLimit: 3,
      activeCount: 0,
      draftLimit: 10,
      draftCount: 0,
      canCreate: true,
      createBlockedReason: null,
      ads: [],
    }),
  );
}

test.describe('Soporte en el panel', () => {
  for (const [name, user] of [
    ['independiente', memberUser],
    ['agencia', agencyUser],
  ] as const) {
    test(`muestra el botón de soporte para cuenta ${name}`, async ({ page }) => {
      await setupPanel(page, user, '+57 300 111 2233');

      await page.goto('/panel/anuncios');

      const support = page.locator('.sidebar-footer').getByRole('link', { name: 'Soporte' });
      await expect(support).toBeVisible({ timeout: 15000 });
      await expect(support).toHaveAttribute(
        'href',
        /^https:\/\/wa\.me\/573001112233\?text=Hola%2C%20necesito%20ayuda%20con%20mi%20cuenta%20en%20SweetScort\.$/,
      );
      await expect(support).toHaveAttribute('target', '_blank');
    });
  }

  test('oculta el botón si no hay WhatsApp de soporte configurado', async ({ page }) => {
    await setupPanel(page, memberUser, '');

    await page.goto('/panel/anuncios');
    await expect(page.getByRole('heading', { name: 'Mis anuncios' })).toBeVisible({
      timeout: 15000,
    });

    await expect(
      page.locator('.sidebar-footer').getByRole('link', { name: 'Soporte' }),
    ).toHaveCount(0);
  });
});
