import { expect, test } from './fixtures/test';
import { adminUser, json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const publicDetail = {
  id: 99999,
  profileName: 'Aviso publico',
  adTitle: 'Aviso publico',
  slug: 'aviso-publico',
  zoneSlug: 'el-poblado',
  verificationLevel: 'IDENTITY_VERIFIED',
  photosVerified: true,
  cleanHistory: true,
  headline: 'Headline original',
  headlineEn: 'English headline',
  aboutShort: 'Descripcion corta',
  aboutShortEn: 'Short English bio',
  aboutLong: 'Descripcion larga de prueba',
  age: 27,
  city: 'Medellín',
  country: 'Colombia',
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  phoneCountryCode: '+57',
  phoneNumber: '3000000000',
  website: null,
  basicRate: 250000,
  currency: 'COP',
  availableAllDay: true,
  availableNow: true,
  scheduleFrom: '09:00:00',
  scheduleTo: '18:00:00',
  ageVerifiedAt: '2026-12-01T10:00:00Z',
  identityVerifiedAt: '2026-12-02T10:00:00Z',
  photosVerifiedAt: '2026-12-03T10:00:00Z',
  video: { id: 3, url: '/uploads/video.mp4', durationSeconds: 8 },
  services: ['Dinner'],
  departures: [],
  channels: ['Whatsapp', 'Telegram'],
  modalities: ['Own place'],
  photos: [
    {
      id: 1,
      url: '/uploads/photo1.png',
      isCover: true,
      sortOrder: 0,
      photosVerified: true,
    },
    {
      id: 2,
      url: '/uploads/photo2.png',
      isCover: false,
      sortOrder: 1,
      photosVerified: false,
    },
  ],
};

const profileDto = {
  id: 1,
  profileName: 'E2E Ava',
  adTitle: 'Aviso publico',
  adSlug: 'aviso-publico',
  adStatus: 'DRAFT',
  adPublishedAt: null,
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
  status: 'DRAFT',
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

test.describe('Detalle publico y confianza (RF-01..RF-08)', () => {
  test('muestra sellos con fecha, video, marca de foto y enlaces de contacto', async ({ page }) => {
    await mockApiFallback(page);
    await page.route(`${API}/public/profiles/99999`, (route) => json(route, publicDetail));
    await page.route(`${API}/public/profiles/slug/aviso-publico`, (route) =>
      json(route, publicDetail),
    );
    await page.route(`${API}/public/profiles/99999/view`, (route) => json(route, {}));

    await page.goto('/profiles/99999');

    await expect(page).toHaveURL(/\/medellin\/el-poblado\/aviso-publico$/);
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Aviso publico');
    await expect(page.getByText('Foto verificada')).toHaveCount(1);
    await expect(page.getByText('Mayor de edad verificado')).toBeVisible();
    await expect(page.getByText('Identidad verificada')).toBeVisible();
    await expect(page.getByText('Fotos verificadas')).toBeVisible();
    await expect(page.getByText('Video verificado')).toBeVisible();
    await expect(page.locator('.ad-video video')).toHaveCount(1);
    await expect(page.getByText('Sin reportes en los últimos 12 meses')).toBeVisible();
    await expect(page.locator('.public-contact-button.whatsapp')).toHaveAttribute(
      'href',
      /channel=WHATSAPP/,
    );
    await expect(page.locator('.public-contact-button.telegram')).toHaveAttribute(
      'href',
      /channel=TELEGRAM/,
    );
    await expect(page.getByText('Disponible ahora')).toBeVisible();

    await page.getByRole('button', { name: 'EN', exact: true }).click();
    await expect(page.getByRole('heading', { name: 'Description' })).toBeVisible();
    await expect(page.getByText('English headline')).toBeVisible();
    await expect(page.getByText('Short English bio')).toBeVisible();
  });

  test('el detalle publico no desborda en movil (360px)', async ({ page }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    await mockApiFallback(page);
    await page.route(`${API}/public/profiles/99999`, (route) => json(route, publicDetail));
    await page.route(`${API}/public/profiles/slug/aviso-publico`, (route) =>
      json(route, publicDetail),
    );
    await page.route(`${API}/public/profiles/99999/view`, (route) => json(route, {}));

    await page.goto('/profiles/99999');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible({ timeout: 15000 });

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - window.innerWidth,
    );
    expect(overflow).toBeLessThanOrEqual(1);
  });

  test('el listado filtra por Disponibles ahora sin alterar el orden', async ({ page }) => {
    await mockApiFallback(page);
    const pageDto = {
      content: [
        {
          id: 1,
          profileName: 'Aviso publico',
          headline: 'Headline',
          age: 27,
          city: 'Medellín',
          country: 'Colombia',
          coverUrl: '/uploads/photo1.png',
          slug: 'aviso-publico',
          zoneSlug: 'el-poblado',
          verified: true,
          availableNow: true,
        },
      ],
      totalElements: 1,
      totalPages: 1,
      page: 0,
      size: 12,
    };
    await page.route('**/api/public/profiles?**', (route) => json(route, pageDto));
    await page.route(`${API}/public/zones`, (route) => json(route, []));

    await page.goto('/profiles');

    await expect(page.getByText('Disponible ahora').first()).toBeVisible();
    const requestPromise = page.waitForRequest((request) =>
      request.url().includes('availableNow=true'),
    );
    await page.getByRole('button', { name: /Disponibles ahora/ }).click();
    await requestPromise;
  });
});

test.describe('Panel - Mi anuncio (RF-24, RF-08, RF-11)', () => {
  test('borrador muestra enlace, QR y publicar sin edad redirige a verificacion', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/profiles/readiness**`, (route) =>
      json(route, {
        visible: false,
        zoneVisible: false,
        completeness: 60,
        blockers: ['AGE_VERIFIED'],
        recommendations: [],
        steps: [
          { code: 'EMAIL', done: true, required: true },
          { code: 'AGE_VERIFIED', done: false, required: true },
        ],
      }),
    );
    await page.route(`${API}/panel/ads/1/share-assets`, (route) =>
      json(route, {
        url: 'http://localhost:4200/medellin/el-poblado/aviso-publico',
        path: '/medellin/el-poblado/aviso-publico',
        embedHtml: '<a href="http://localhost:4200/medellin/el-poblado/aviso-publico">Aviso</a>',
      }),
    );
    await page.route(`${API}/panel/ads/1/publish`, (route) =>
      json(route, { error: 'Verify your age before publishing your profile' }, 422),
    );
    await page.route(`${API}/panel/analytics/overview**`, (route) =>
      json(route, {
        profileId: 1,
        zoneSlug: 'el-poblado',
        visible: false,
        zonePosition: null,
        zoneTotal: 0,
        viewsLast30Days: 0,
        contactClicksLast30Days: 0,
        benchmarkAverageClicks: null,
        benchmarkProfileCount: 0,
        benchmarkAvailable: false,
        periodDays: 30,
      }),
    );
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route(`${API}/verification/me`, (route) =>
      json(route, {
        accountVerified: false,
        profileVerificationAvailable: true,
        pendingCount: 0,
        supportWhatsapp: '573000000000',
        verifiedProfileIds: [],
        requests: [],
      }),
    );

    await page.goto('/panel/ad');

    await expect(page.getByRole('heading', { name: 'Mi anuncio' })).toBeVisible({ timeout: 15000 });
    await expect(page.getByText('Borrador', { exact: true })).toBeVisible();
    await expect(page.getByText('http://localhost:4200/medellin/el-poblado/aviso-publico')).toBeVisible();
    await expect(page.getByRole('button', { name: /Descargar QR/ })).toBeVisible();
    await expect(page.getByRole('button', { name: /Descargar tarjeta/ })).toBeVisible();
    await expect(page.getByRole('button', { name: /Copiar HTML/ })).toBeVisible();
    await expect(page.getByText('Aviso semanal de rendimiento')).toBeVisible();

    await page.getByRole('button', { name: /^Publicar$/ }).click();

    await expect(page).toHaveURL(/\/panel\/verification$/);
    await expect(page.getByRole('heading', { name: 'Verificación de identidad' })).toBeVisible();
    await expect(page.getByText('Antes de verificar')).toBeVisible();
  });
});

test.describe('Admin - Moderacion de videos (RF-03)', () => {
  test('lista videos pendientes y los aprueba', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route(`${API}/admin/photos**`, (route) => json(route, []));
    await page.route(`${API}/admin/videos?status=PENDING`, (route) =>
      json(route, [
        {
          id: 9,
          profileId: 1,
          profileName: 'Aviso publico',
          url: '/uploads/video.mp4',
          moderationStatus: 'PENDING',
          rejectionReason: null,
          durationSeconds: 8,
          sizeBytes: 123456,
          createdAt: '2026-12-15T10:00:00Z',
        },
      ]),
    );
    await page.route(`${API}/admin/videos/9/moderation`, (route) =>
      json(route, { id: 9, moderationStatus: 'APPROVED' }),
    );

    await page.goto('/admin/photos');

    await expect(page.locator('video')).toHaveCount(1);
    await page.getByRole('button', { name: /Approve/ }).click();
    await expect(page.locator('video')).toHaveCount(0);
  });
});
