import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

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
  birthDate: '1999-01-01',
  birthDateEstimated: false,
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  country: 'Colombia',
  nationality: 'Colombia',
  city: 'Medellín',
  phoneCountryCode: '+57',
  phoneNumber: '3001234567',
  availableAllDay: true,
  scheduleFrom: '09:00:00',
  scheduleTo: '18:00:00',
  website: null,
  basicRate: 250000,
  currency: 'COP',
  serviceIds: [],
  departureIds: [],
  channelIds: [],
  modalityIds: [],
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

const ad = {
  id: 5,
  profileId: 1,
  title: 'Aviso publico',
  slug: 'aviso-publico',
  status: 'ACTIVE',
  city: 'Medellín',
  zoneSlug: 'el-poblado',
  summary: 'Resumen',
  description: 'Descripcion',
  priceFrom: 250000,
  currency: 'COP',
  availableAllDay: true,
  scheduleFrom: null,
  scheduleTo: null,
  coverPhotoId: null,
  coverUrl: null,
  publishedAt: '2026-12-15T10:00:00Z',
  moderationReason: null,
  createdAt: '2026-12-15T10:00:00Z',
  updatedAt: '2026-12-15T10:00:00Z',
  photoIds: [],
  serviceIds: [],
  modalityIds: [],
};

const previewDetail = {
  id: 99999,
  adId: 5,
  profileName: 'E2E Ava',
  profileAlias: 'E2E Ava',
  adTitle: 'Aviso publico',
  headline: 'Headline',
  headlineEn: '',
  aboutShort: 'Descripcion corta',
  aboutShortEn: '',
  aboutLong: 'Descripcion larga',
  age: 27,
  city: 'Medellín',
  country: 'Colombia',
  zoneSlug: 'el-poblado',
  verificationLevel: 'IDENTITY_VERIFIED',
  photosVerified: true,
  cleanHistory: true,
  photos: [],
  services: [],
  departures: [],
  modalities: [],
  channels: [],
  language: 'es',
};

async function mockPanel(page: Parameters<typeof mockApiFallback>[0]): Promise<void> {
  await mockApiFallback(page);
  await seedSession(page, memberUser);
  await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
  await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
  await page.route(`${API}/subscriptions/me`, (route) =>
    json(route, {
      planCode: 'FREE',
      planName: 'Free',
      status: 'ACTIVE',
      monthlyPriceCop: 0,
      maxProfiles: 3,
      includedBoosts: 0,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    }),
  );
  await page.route('**/api/public/zones', (route) =>
    json(route, [
      {
        slug: 'el-poblado',
        name: 'El Poblado',
        city: 'Medellín',
        citySlug: 'medellin',
        profileCount: 12,
      },
    ]),
  );
  await page.route(`${API}/panel/notifications/weekly`, (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
  );
  await page.route(`${API}/panel/listings`, (route) =>
    json(route, {
      planName: 'Free',
      activeLimit: 3,
      activeCount: 1,
      draftLimit: 10,
      draftCount: 0,
      canCreate: true,
      createBlockedReason: null,
      ads: [{ ad, viewsLast30Days: 0, contactClicksLast30Days: 0 }],
    }),
  );
  await page.route(`${API}/panel/listings/5/preview`, (route) => json(route, previewDetail));
}

test.describe('Panel - Ver anuncio', () => {
  test('el botón Ver apunta a la vista previa y abrirla no redirige al login ni al overview', async ({
    page,
  }) => {
    await mockPanel(page);

    await page.goto('/panel/anuncios');
    await expect(page.getByRole('heading', { name: 'Mis anuncios' })).toBeVisible({
      timeout: 15000,
    });
    const ver = page.getByRole('link', { name: 'Ver', exact: true });
    await expect(ver).toHaveAttribute('href', '/preview/listings/5');
    await expect(ver).toHaveAttribute('target', '_blank');

    await page.goto('/preview/listings/5');

    await expect(page).toHaveURL(/\/preview\/listings\/5$/);
    await expect(page.getByRole('heading', { name: 'Aviso publico' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page).toHaveTitle(/Vista previa/);
  });
});
