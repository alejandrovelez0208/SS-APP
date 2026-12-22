import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const baseProfile = {
  id: 1,
  profileName: 'Ava',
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
  phoneCountryCode: '+57',
  phoneNumber: '3001234567',
  website: null,
  channelIds: [1],
  photos: [],
  status: 'ACTIVE',
  verificationStatus: 'VERIFIED',
  complete: true,
  updatedAt: '2026-12-15T10:00:00Z',
};

const secondProfile = {
  ...baseProfile,
  id: 2,
  profileName: 'Zoe',
  nationality: 'Venezuela',
};

const adDto = {
  id: 5,
  profileId: 1,
  title: 'Aviso público',
  slug: 'aviso-publico',
  status: 'ACTIVE',
  city: 'Medellín',
  zoneSlug: 'el-poblado',
  summary: 'Resumen',
  description: 'Descripción',
  priceFrom: 90000,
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
  modalityIds: [1],
};

function overviewDto(profileId: number) {
  return {
    profileId,
    zoneSlug: 'el-poblado',
    visible: true,
    zonePosition: 2,
    zoneTotal: 12,
    viewsLast30Days: 45,
    uniqueViewsLast30Days: 30,
    contactClicksLast30Days: 6,
    contactRate: 20,
    previousViews: 20,
    previousContactClicks: 3,
    viewsChangePercent: 125,
    contactClicksChangePercent: 100,
    benchmarkAverageClicks: 4.5,
    benchmarkProfileCount: 5,
    benchmarkAvailable: true,
    periodDays: 30,
    dailySeries: [
      { date: '2026-12-20', views: 5, uniqueViews: 4, contactClicks: 1 },
      { date: '2026-12-21', views: 8, uniqueViews: 6, contactClicks: 2 },
    ],
    weekdayDemand: [
      { slot: 0, views: 10, contactClicks: 1 },
      { slot: 4, views: 24, contactClicks: 4 },
      { slot: 5, views: 11, contactClicks: 1 },
    ],
    hourDemand: [
      { slot: 20, views: 18, contactClicks: 4 },
      { slot: 21, views: 12, contactClicks: 2 },
      { slot: 10, views: 5, contactClicks: 0 },
    ],
    ads: [
      {
        adId: 5,
        title: profileId === 1 ? 'Aviso público' : 'Aviso Zoe',
        status: 'ACTIVE',
        views: 45,
        uniqueViews: 30,
        contactClicks: 6,
        contactRate: 20,
      },
    ],
    boostImpact: {
      active: false,
      boostedDays: 0,
      boostedViews: 0,
      boostedContactClicks: 0,
      boostedViewsPerDay: null,
      nonBoostedViewsPerDay: null,
    },
  };
}

async function mockProfiles(
  page: Parameters<typeof mockApiFallback>[0],
  subscription: Record<string, unknown>,
  profiles = [baseProfile],
  user = memberUser,
): Promise<void> {
  await mockApiFallback(page);
  await seedSession(page, user);
  await page.route(`${API}/auth/current-user`, (route) => json(route, user));
  await page.route(`${API}/profiles`, (route) => json(route, profiles));
  await page.route(`${API}/subscriptions/me`, (route) => json(route, subscription));
  await page.route(`${API}/panel/notifications/weekly`, (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: user.email }),
  );
}

test.describe('Panel - Analítica diferencial', () => {
  test('Free no accede a analítica y ve la invitación a mejorar plan', async ({ page }) => {
    let analyticsCalls = 0;
    await mockProfiles(page, {
      planCode: 'FREE',
      planName: 'Free',
      status: 'ACTIVE',
      monthlyPriceCop: 0,
      maxProfiles: 3,
      includedBoosts: 0,
      analytics: false,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    });
    await page.route('**/api/panel/analytics/**', (route) => {
      analyticsCalls += 1;
      return json(route, { error: 'not allowed' }, 403);
    });
    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 1,
        draftLimit: 10,
        draftCount: 0,
        canCreate: true,
        createBlockedReason: null,
        analyticsEnabled: false,
        ads: [{ ad: adDto, viewsLast30Days: 10, contactClicksLast30Days: 2 }],
      }),
    );

    await page.goto('/panel/analytics');
    await expect(page.getByText('La analítica está disponible en Pro y Agency')).toBeVisible();
    await expect(page.getByRole('link', { name: 'Ver planes' })).toBeVisible();
    expect(analyticsCalls).toBe(0);

    await page.goto('/panel/anuncios');
    await expect(page.locator('.listing-upsell')).toContainText(
      'La analítica de vistas y clics está disponible en Pro y Agency.',
    );
    await expect(page.locator('.listing-metrics')).toHaveCount(0);
  });

  test('Pro muestra métricas diferenciales, demanda, anuncios y recomendaciones', async ({
    page,
  }) => {
    await mockProfiles(page, {
      planCode: 'PRO',
      planName: 'Pro',
      status: 'ACTIVE',
      monthlyPriceCop: 69000,
      maxProfiles: 3,
      includedBoosts: 2,
      analytics: true,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    });
    const requestedProfiles: string[] = [];
    await page.route('**/api/panel/analytics/overview**', (route) => {
      const profileId = new URL(route.request().url()).searchParams.get('profileId') ?? '1';
      requestedProfiles.push(profileId);
      return json(route, overviewDto(Number(profileId)));
    });

    await page.goto('/panel/analytics');

    await expect(page.getByRole('heading', { name: 'Analítica', exact: true })).toBeVisible();
    const cards = page.locator('.kpi-card');
    const uniqueCard = cards.filter({ hasText: 'Vistas únicas' }).first();
    await expect(uniqueCard).toContainText('30');
    await expect(uniqueCard).toContainText('45 visitas totales');
    await expect(uniqueCard).toContainText('+125% vs. periodo anterior');
    await expect(cards.filter({ hasText: 'Clics de contacto' }).first()).toContainText('6');
    await expect(cards.filter({ hasText: 'Tasa de contacto (CTR)' }).first()).toContainText('20%');
    await expect(cards.filter({ hasText: 'Posición en tu zona' }).first()).toContainText('#2');
    await expect(cards.filter({ hasText: 'Posición en tu zona' }).first()).toContainText(
      'de 12 anuncios en el-poblado',
    );
    await expect(page.getByText('4.5 clics')).toBeVisible();
    await expect(page.getByText('Aviso público')).toBeVisible();
    await expect(page.getByRole('link', { name: 'Analítica' })).toBeVisible();
    await expect(page.locator('.recommendations')).toContainText('No usaste boosts');
    await expect(page.locator('.recommendations')).toContainText('posición 2 de 12');
    await expect(page.locator('.chart-col')).toHaveCount(2);
    expect(requestedProfiles).toContain('1');
  });

  test('Agency muestra consolidado y ranking de perfiles', async ({ page }) => {
    const agencyUser = { ...memberUser, accountType: 'AGENCY', profileId: 1 };
    await mockProfiles(
      page,
      {
        planCode: 'AGENCY_3',
        planName: 'Agency 3',
        status: 'ACTIVE',
        monthlyPriceCop: 149000,
        maxProfiles: 6,
        includedBoosts: 4,
        analytics: true,
        startsAt: '2026-12-15T10:00:00Z',
        endsAt: null,
      },
      [baseProfile, secondProfile],
      agencyUser,
    );
    await page.route(`${API}/panel/analytics/account`, (route) =>
      json(route, {
        analyticsEnabled: true,
        periodDays: 30,
        views: 80,
        uniqueViews: 55,
        contactClicks: 10,
        contactRate: 18.2,
        previousViews: 60,
        previousContactClicks: 8,
        viewsChangePercent: 33.3,
        contactClicksChangePercent: 25,
        profiles: [
          {
            rank: 1,
            profileId: 2,
            profileName: 'Zoe',
            visible: true,
            zoneSlug: 'el-poblado',
            zonePosition: 1,
            zoneTotal: 12,
            views: 50,
            uniqueViews: 35,
            contactClicks: 7,
            contactRate: 20,
            benchmarkAvailable: true,
            benchmarkAverageClicks: 4.5,
            boostActive: true,
          },
          {
            rank: 2,
            profileId: 1,
            profileName: 'Ava',
            visible: true,
            zoneSlug: 'el-poblado',
            zonePosition: 3,
            zoneTotal: 12,
            views: 30,
            uniqueViews: 20,
            contactClicks: 3,
            contactRate: 15,
            benchmarkAvailable: true,
            benchmarkAverageClicks: 4.5,
            boostActive: false,
          },
        ],
      }),
    );
    const requestedProfiles: string[] = [];
    await page.route('**/api/panel/analytics/overview**', (route) => {
      const profileId = new URL(route.request().url()).searchParams.get('profileId') ?? '1';
      requestedProfiles.push(profileId);
      return json(route, overviewDto(Number(profileId)));
    });

    await page.goto('/panel/analytics');

    await expect(page.getByText('Resumen de la agencia')).toBeVisible();
    await expect(page.getByText('Ranking de perfiles')).toBeVisible();
    await expect(page.locator('.ranking-item')).toHaveCount(2);
    await expect(page.locator('.ranking-item').first()).toContainText('#1');
    await expect(page.locator('.ranking-item').first()).toContainText('Zoe');
    await expect(page.locator('.ranking-item').first()).toContainText('Boost activo');
    await expect(page.getByText('55', { exact: true })).toBeVisible();
    await expect(page.getByText('10', { exact: true })).toBeVisible();

    await page.locator('.ranking-item').nth(1).click();
    await expect.poll(() => requestedProfiles).toContain('1');
    await expect(page.getByRole('heading', { name: /Rendimiento de Ava/ })).toBeVisible();
  });
});
