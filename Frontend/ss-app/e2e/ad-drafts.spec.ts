import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const zones = [
  {
    id: 1,
    slug: 'el-poblado',
    name: 'El Poblado',
    city: 'Medellín',
    citySlug: 'medellin',
    profileCount: 12,
  },
];

const profileDto = {
  id: 1,
  profileName: 'E2E Ava',
  adTitle: 'Aviso publico',
  adSlug: 'aviso-publico',
  adStatus: 'ACTIVE',
  adPublishedAt: '2026-12-15T10:00:00Z',
  availableNowUntil: null,
  slug: 'aviso-publico',
  zoneSlug: 'el-poblado',
  gender: 'FEMALE',
  age: 27,
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  country: 'Colombia',
  city: 'Medellín',
  phoneCountryCode: '+57',
  phoneNumber: '3000000000',
  availableAllDay: true,
  scheduleFrom: '09:00:00',
  scheduleTo: '18:00:00',
  website: null,
  basicRate: 250000,
  currency: 'COP',
  serviceIds: [1],
  departureIds: [],
  channelIds: [1],
  modalityIds: [1],
  status: 'ACTIVE',
  verificationStatus: 'VERIFIED',
  completedAt: null,
  complete: true,
  updatedAt: '2026-12-15T10:00:00Z',
  headline: 'Headline',
  headlineEn: '',
  aboutShort: 'Short',
  aboutShortEn: '',
  aboutLong: 'Long',
  bustCm: null,
  waistCm: null,
  hipsCm: null,
  photos: [],
};

const subscriptionDto = {
  planCode: 'FREE',
  planName: 'Free',
  status: 'ACTIVE',
  monthlyPriceCop: 0,
  maxProfiles: 3,
  includedBoosts: 0,
  startsAt: '2026-12-15T10:00:00Z',
  endsAt: null,
};

const activeAd = {
  id: 5,
  profileId: 1,
  title: 'Aviso publico',
  slug: 'aviso-publico',
  status: 'ACTIVE',
  city: 'Medellín',
  zoneSlug: 'el-poblado',
  summary: 'Resumen activo',
  description: 'Descripción activa',
  priceFrom: 250000,
  currency: 'COP',
  availableAllDay: true,
  scheduleFrom: null,
  scheduleTo: null,
  coverPhotoId: 11,
  coverUrl: '/uploads/e2e-ava.jpg',
  publishedAt: '2026-12-15T10:00:00Z',
  moderationReason: null,
  createdAt: '2026-12-15T10:00:00Z',
  updatedAt: '2026-12-15T10:00:00Z',
  photoIds: [11],
  serviceIds: [1],
  modalityIds: [2],
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  bustCm: null,
  waistCm: null,
  hipsCm: null,
};

const approvedCandidate = {
  id: 11,
  url: '/uploads/e2e-ava.jpg',
  moderationStatus: 'APPROVED',
  rejectionReason: null,
  sortOrder: 0,
  cover: true,
  photosVerified: true,
};

async function routePanelBasics(page: import('@playwright/test').Page): Promise<void> {
  await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
  await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
  await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
  await page.route(`${API}/public/zones`, (route) => json(route, [zones[0]]));
  await page.route(`${API}/catalogs?**`, (route) => json(route, []));
  await page.route(`${API}/panel/notifications/weekly`, (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
  );
}

test.describe('Borradores locales por cuenta (HU-05)', () => {
  test('solo recupera el borrador de la cuenta, perfil y anuncio actuales', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await routePanelBasics(page);
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) =>
      json(route, [approvedCandidate]),
    );
    await page.route(`${API}/panel/listings/5`, (route) => json(route, activeAd));

    await page.addInitScript(() => {
      localStorage.setItem(
        'ss.adDraft.10.1.5',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Borrador cuenta 10' } }),
      );
      localStorage.setItem(
        'ss.adDraft.11.1.5',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Borrador cuenta 11' } }),
      );
      localStorage.setItem(
        'ss.adDraft.10.2.5',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Borrador otro perfil' } }),
      );
    });

    await page.goto('/panel/anuncios/5/edit');

    await expect(page.getByText('¿Recuperar cambios sin guardar?')).toBeVisible({ timeout: 15000 });
    await page.locator('.confirm-dialog .confirm-btn').click();
    await expect(page.getByRole('heading', { name: /Editar anuncio: Aviso publico/ })).toBeVisible();
    await page.getByRole('button', { name: /Siguiente/ }).click();
    await expect(page.locator('.listing-step textarea').first()).toHaveValue('Borrador cuenta 10');
  });

  test('al cerrar sesión elimina los borradores de la cuenta y conserva los de otras', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await routePanelBasics(page);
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
    await page.route(`${API}/auth/logout`, (route) => json(route, {}));

    await page.addInitScript(() => {
      localStorage.setItem(
        'ss.adDraft.10.1.5',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Mío' } }),
      );
      localStorage.setItem(
        'ss.adDraft.10.2.new',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Mío nuevo' } }),
      );
      localStorage.setItem(
        'ss.adDraft.20.1.5',
        JSON.stringify({ savedAt: '2026-12-15T11:00:00Z', payload: { summary: 'Otra cuenta' } }),
      );
      localStorage.setItem('ss.favorites', '["1"]');
    });

    await page.goto('/panel/anuncios');
    await expect(page.getByRole('heading', { name: 'Mis anuncios' })).toBeVisible({
      timeout: 15000,
    });

    const logoutButton = page
      .locator('.sidebar-footer')
      .getByRole('button', { name: 'Cerrar sesión' });
    await expect(logoutButton).toBeVisible();
    await logoutButton.click();
    const confirmButton = page.locator('.confirm-dialog .confirm-btn');
    await expect(confirmButton).toBeVisible();
    await confirmButton.click();
    await expect(page).toHaveURL(/\/login$/);

    const keys = await page.evaluate(() =>
      Object.keys(localStorage).filter((key) => key.startsWith('ss.adDraft.')).sort(),
    );
    expect(keys).toEqual(['ss.adDraft.20.1.5']);
    expect(await page.evaluate(() => localStorage.getItem('ss.favorites'))).toBe('["1"]');
  });
});
