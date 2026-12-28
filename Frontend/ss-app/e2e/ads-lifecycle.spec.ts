import { expect, test } from './fixtures/test';
import {
  adminUser,
  json,
  memberUser,
  mockApiFallback,
  seedSession,
} from './fixtures/api';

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

const zones = [
  {
    slug: 'el-poblado',
    name: 'El Poblado',
    city: 'Medellín',
    citySlug: 'medellin',
    profileCount: 12,
  },
];

const approvedCandidate = {
  id: 11,
  url: '/uploads/e2e-ava.jpg',
  moderationStatus: 'APPROVED',
  rejectionReason: null,
  sortOrder: 0,
  cover: true,
  photosVerified: true,
};

const publicDetail = (slug: string) => ({
  id: 99999,
  adId: 55,
  profileName: 'Aviso publico',
  adTitle: 'Aviso publico',
  slug,
  zoneSlug: 'el-poblado',
  verificationLevel: 'IDENTITY_VERIFIED',
  photosVerified: true,
  cleanHistory: true,
  headline: 'Headline',
  headlineEn: '',
  aboutShort: 'Descripcion corta',
  aboutShortEn: '',
  aboutLong: 'Descripcion larga',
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
  services: ['Dinner'],
  departures: [],
  channels: ['WhatsAPP'],
  modalities: ['Own place'],
  photos: [],
  video: null,
});

const publicPageDto = {
  content: [
    {
      id: 99999,
      adId: 55,
      profileName: 'Aviso publico',
      adTitle: 'Aviso publico',
      headline: 'Headline',
      age: 27,
      city: 'Medellín',
      country: 'Colombia',
      coverUrl: null,
      slug: 'aviso-publico',
      zoneSlug: 'el-poblado',
      verificationLevel: 'IDENTITY_VERIFIED',
      verified: true,
      availableNow: true,
      services: ['Dinner'],
      basicRate: 250000,
      currency: 'COP',
    },
  ],
  totalElements: 1,
  totalPages: 1,
  page: 0,
  size: 12,
};

const emptyPageDto = {
  content: [],
  totalElements: 0,
  totalPages: 0,
  page: 0,
  size: 12,
};

test.describe('Anuncios - Flujo completo y reglas (RF-28..RF-36)', () => {
  test('crear anuncio, publicar, ver en el listado, pausar y quedar en 404', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);

    let ad = {
      id: 5,
      profileId: 1,
      title: '',
      slug: 'aviso-publico',
      status: 'DRAFT',
      city: 'Medellín',
      zoneSlug: '',
      summary: '',
      description: '',
      priceFrom: null as number | null,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: null as string | null,
      scheduleTo: null as string | null,
      coverPhotoId: null as number | null,
      coverUrl: null as string | null,
      publishedAt: null as string | null,
      moderationReason: null as string | null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [] as number[],
      serviceIds: [] as number[],
      modalityIds: [] as number[],
    };
    let publishedActive = false;
    let paused = false;

    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/public/zones`, (route) => json(route, zones));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    await page.route(`${API}/panel/listings`, async (route) => {
      if (route.request().method() !== 'GET') {
        await route.fallback();
        return;
      }
      await json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: ad.status === 'ACTIVE' ? 1 : 0,
        draftLimit: 10,
        draftCount: ad.status === 'DRAFT' ? 1 : 0,
        canCreate: true,
        createBlockedReason: null,
        ads: [{ ad: { ...ad }, viewsLast30Days: 0, contactClicksLast30Days: 0 }],
      });
    });

    await page.route(`${API}/panel/listings`, async (route) => {
      if (route.request().method() !== 'POST') {
        await route.fallback();
        return;
      }
      const body = route.request().postDataJSON() as Record<string, unknown>;
      ad = { ...ad, ...body } as typeof ad;
      await json(route, ad);
    });

    await page.route(`${API}/panel/listings/5`, async (route) => {
      if (route.request().method() === 'PUT') {
        const body = route.request().postDataJSON() as Record<string, unknown>;
        ad = { ...ad, ...body } as typeof ad;
      }
      await json(route, ad);
    });
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) =>
      json(route, [approvedCandidate]),
    );
    await page.route(`${API}/panel/listings/5/publish`, async (route) => {
      ad = { ...ad, status: 'ACTIVE', publishedAt: '2026-12-16T10:00:00Z' } as typeof ad;
      publishedActive = true;
      paused = false;
      await json(route, ad);
    });
    await page.route(`${API}/panel/listings/5/pause`, async (route) => {
      ad = { ...ad, status: 'PAUSED' } as typeof ad;
      publishedActive = false;
      paused = true;
      await json(route, ad);
    });

    await page.route(`${API}/public/listings?**`, (route) =>
      json(route, publishedActive ? publicPageDto : emptyPageDto),
    );
    await page.route(`${API}/public/listings/by-profile/99999`, (route) =>
      publishedActive
        ? json(route, publicDetail('aviso-publico'))
        : json(route, { error: 'Anuncio no encontrado' }, 404),
    );
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      publishedActive
        ? json(route, publicDetail('aviso-publico'))
        : json(route, { error: 'Anuncio no encontrado' }, 404),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));

    await page.goto('/panel/anuncios/new');
    await expect(page.getByRole('heading', { name: 'Crear anuncio' })).toBeVisible({
      timeout: 15000,
    });

    await page.getByPlaceholder(/Ej\./).fill('Aviso publico');
    await page.locator('.listing-step select').first().selectOption('el-poblado');
    await page.getByRole('button', { name: /Siguiente/ }).click();

    await expect(page.getByText('Paso 2 de 4')).toBeVisible();
    await expect(page.getByText('Plantilla 1')).toHaveCount(0);
    const priceInput = page.locator('#section-price input');
    await priceInput.fill('90000');
    await expect(priceInput).toHaveValue('90.000');
    await page.getByRole('button', { name: /Atención personalizada/ }).click();
    await expect(page.getByText('Ejemplo aplicado. Puedes editarlo o deshacerlo.')).toBeVisible();
    await page.getByRole('button', { name: /Siguiente/ }).click();

    await expect(page.getByText('Paso 3 de 4')).toBeVisible();
    await expect(page.getByText('Fotos', { exact: true }).first()).toBeVisible();
    await page.locator('.candidate input[type="checkbox"]').first().check();
    await page.getByRole('button', { name: /Siguiente/ }).click();

    await expect(page.getByText('Paso 4 de 4')).toBeVisible();
    await expect(page.getByRole('button', { name: /Publicar anuncio/ })).toBeVisible();
    await page.getByRole('button', { name: /Publicar anuncio/ }).click();

    await expect(page).toHaveURL(/\/panel\/anuncios$/);
    await expect(page.getByText('Publicado', { exact: true })).toBeVisible();
    expect(publishedActive).toBe(true);
    expect(ad.priceFrom).toBe(90000);

    await page.goto('/profiles');
    await expect(page.getByText('Aviso publico').first()).toBeVisible();

    await page.goto('/panel/anuncios');
    await expect(page.getByRole('button', { name: /^Pausar$/ })).toBeVisible();
    await page.getByRole('button', { name: /^Pausar$/ }).click();
    await expect(page.getByText('Pausado', { exact: true })).toBeVisible();
    expect(paused).toBe(true);

    await page.goto('/profiles/99999');
    await expect(page.getByText('Anuncio no encontrado o no disponible.')).toBeVisible({
      timeout: 15000,
    });
  });

  test('bloquea la creacion cuando se alcanza el limite de anuncios activos del plan', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 3,
        draftLimit: 10,
        draftCount: 0,
        canCreate: false,
        createBlockedReason: 'Alcanzaste el límite de 3 anuncios activos de tu plan.',
        ads: [],
      }),
    );

    await page.goto('/panel/anuncios');

    await expect(page.getByText('Plan Free: 3 de 3 anuncios activos')).toBeVisible({
      timeout: 15000,
    });
    await expect(
      page.getByText('Alcanzaste el límite de 3 anuncios activos de tu plan.'),
    ).toBeVisible();
    const upgrade = page.getByRole('link', { name: /Mejorar plan/ });
    await expect(upgrade).toHaveAttribute('href', '/precios?audience=INDEPENDENT');

    const createLink = page.getByRole('link', { name: /Crear anuncio/ });
    await expect(createLink).toHaveClass(/disabled/);

    await page.route(`${API}/public/plans**`, (route) =>
      json(route, [
        {
          code: 'FREE',
          name: 'Free',
          priceCop: 0,
          maxProfiles: 3,
          includedBoosts: 0,
          maxPhotos: 3,
          analytics: false,
          features: 'Plan gratuito',
          benefits: ['Plan gratuito'],
          featured: false,
          ctaLabel: 'Empezar gratis',
          ctaRoute: '/signup',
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
          features: 'Analítica',
          benefits: ['Analítica'],
          featured: true,
          ctaLabel: 'Elegir plan',
          ctaRoute: '/panel/anuncios',
          audience: 'INDEPENDENT',
        },
      ]),
    );
    await upgrade.click();
    await expect(page).toHaveURL(/\/precios\?audience=INDEPENDENT$/);
    await expect(page.getByRole('heading', { name: 'Planes para independientes' })).toBeVisible();
    await expect(page.locator('.plan-card.featured')).toContainText('Pro');
    await expect(page.locator('.plan-card.featured')).toContainText('Recomendado');
  });

  test('bloquea seleccionar o marcar portada con fotos no aprobadas', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);

    const editingAd = {
      id: 5,
      profileId: 1,
      title: 'Aviso publico',
      slug: 'aviso-publico',
      status: 'DRAFT',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripcion',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: null,
      scheduleTo: null,
      coverPhotoId: 11,
      coverUrl: null,
      publishedAt: null,
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [11],
      serviceIds: [],
      modalityIds: [],
    };

    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/public/zones`, (route) => json(route, zones));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));
    await page.route(`${API}/panel/listings/5`, (route) => json(route, editingAd));
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) =>
      json(route, [
        approvedCandidate,
        {
          id: 12,
          url: '/uploads/pending.jpg',
          moderationStatus: 'PENDING',
          rejectionReason: null,
          sortOrder: 1,
          cover: false,
          photosVerified: false,
        },
        {
          id: 13,
          url: '/uploads/rejected.jpg',
          moderationStatus: 'REJECTED',
          rejectionReason: 'Foto borrosa',
          sortOrder: 2,
          cover: false,
          photosVerified: false,
        },
      ]),
    );

    await page.goto('/panel/anuncios/5/edit');
    await expect(page.getByRole('heading', { name: 'Editar anuncio' })).toBeVisible({
      timeout: 15000,
    });

    for (let nextStep = 2; nextStep <= 3; nextStep += 1) {
      await page.getByRole('button', { name: /Siguiente/ }).click();
      await expect(page.getByText(`Paso ${nextStep} de 4`)).toBeVisible({ timeout: 15000 });
    }
    await expect(page.getByText('Solo las fotos aprobadas se pueden seleccionar')).toBeVisible({ timeout: 15000 });

    const candidates = page.locator('.candidate');
    await expect(candidates).toHaveCount(3);
    await expect(candidates.nth(0).locator('input[type="checkbox"]')).toBeEnabled();
    await expect(candidates.nth(1).locator('input[type="checkbox"]')).toBeDisabled();
    await expect(candidates.nth(2).locator('input[type="checkbox"]')).toBeDisabled();
    await expect(candidates.nth(1).locator('input[type="radio"]')).toBeDisabled();
    await expect(candidates.nth(2).locator('input[type="radio"]')).toBeDisabled();
    await expect(page.getByText(/En revisi/)).toBeVisible();
    await expect(page.getByText(/Rechazada/)).toBeVisible();
    await expect(page.getByText(/Foto borrosa/)).toBeVisible();
  });

  test('las plantillas protegen el texto, confirman y permiten deshacer', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);

    const editingAd = {
      id: 5,
      profileId: 1,
      title: 'Aviso publico',
      slug: 'aviso-publico',
      status: 'DRAFT',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Mi texto propio',
      description: 'Mi descripción larga propia',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: null,
      scheduleTo: null,
      coverPhotoId: null,
      coverUrl: null,
      publishedAt: null,
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [],
      serviceIds: [],
      modalityIds: [],
    };

    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/public/zones`, (route) => json(route, zones));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));
    await page.route(`${API}/panel/listings/5`, (route) => json(route, editingAd));
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) => json(route, []));

    await page.goto('/panel/anuncios/5/edit');
    await expect(page.getByRole('heading', { name: 'Editar anuncio' })).toBeVisible({
      timeout: 15000,
    });
    await page.getByRole('button', { name: /Siguiente/ }).click();
    await expect(page.getByText('Paso 2 de 4')).toBeVisible();
    await expect(page.getByText('¿No sabes cómo describirlo? Usa un ejemplo')).toBeVisible();

    await page.getByRole('button', { name: /Cenas y eventos/ }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await expect(page.getByText('¿Reemplazar tu descripción?')).toBeVisible();
    await page.locator('.confirm-dialog .cancel-btn').click();
    await expect(page.locator('.listing-step textarea').first()).toHaveValue('Mi texto propio');

    await page.getByRole('button', { name: /Cenas y eventos/ }).click();
    await page.locator('.confirm-dialog .confirm-btn').click();
    await expect(page.locator('.listing-step textarea').first()).toHaveValue(
      'Acompañamiento para cenas, eventos y planes especiales.',
    );
    await expect(page.getByText('Ejemplo aplicado. Puedes editarlo o deshacerlo.')).toBeVisible();
    await expect(page.locator('.live-preview .live-summary')).toContainText('Acompañamiento para cenas');

    await page.getByRole('button', { name: 'Deshacer' }).click();
    await expect(page.locator('.listing-step textarea').first()).toHaveValue('Mi texto propio');
    await expect(page.getByText('Se restauró tu descripción anterior.')).toBeVisible();

    await page.setViewportSize({ width: 500, height: 800 });
    await page.getByRole('button', { name: 'Ver como visitante' }).click();
    await expect(page.locator('.live-preview.show-mobile')).toBeVisible();
    await page.getByRole('button', { name: 'Cerrar vista previa' }).click();
    await expect(page.locator('.live-preview.show-mobile')).toHaveCount(0);
  });

  test('un slug viejo redirige a la URL canonica del anuncio', async ({ page }) => {
    await mockApiFallback(page);
    await page.route(`${API}/public/listings/slug/aviso-viejo`, (route) =>
      json(route, publicDetail('aviso-nuevo')),
    );
    await page.route(`${API}/public/listings/slug/aviso-nuevo`, (route) =>
      json(route, publicDetail('aviso-nuevo')),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));

    await page.goto('/medellin/el-poblado/aviso-viejo');

    await expect(page).toHaveURL(/\/medellin\/el-poblado\/aviso-nuevo$/, { timeout: 15000 });
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Aviso publico');
  });

  test('desactivar una cuenta en admin envia enabled=false', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, adminUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, adminUser));
    await page.route(`${API}/users/overview`, (route) =>
      json(route, { total: 1, active: 1, inactive: 0 }),
    );

    const directoryUser = {
      id: 7,
      email: 'owner@ss-app.test',
      emailVerified: true,
      enabled: true,
      lastLoginAt: null,
      createdAt: '2026-12-15T10:00:00Z',
      role: 'USER',
      userName: 'owner',
      accountType: 'INDEPENDENT',
      accountStatus: 'ACTIVE',
    };

    await page.route(`${API}/users/page?**`, (route) =>
      json(route, {
        content: [directoryUser],
        totalElements: 1,
        totalPages: 1,
        number: 0,
        size: 5,
      }),
    );

    let statusPayload: { enabled?: boolean } | null = null;
    await page.route(`${API}/users/7/status`, async (route) => {
      statusPayload = route.request().postDataJSON() as { enabled?: boolean };
      await json(route, { ...directoryUser, enabled: false });
    });

    await page.goto('/admin/user-control');
    await expect(page.getByRole('heading', { name: 'Control de usuarios' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('owner@ss-app.test').first()).toBeVisible();

    await page.getByRole('button', { name: 'Deactivate', exact: true }).first().click();
    await page.locator('.confirm-dialog .confirm-btn').click();

    await expect(page.getByText('Account deactivated.')).toBeVisible();
    expect(statusPayload).toEqual({ enabled: false });
  });

  test('explica que el anuncio es lo que se publica y mide su completitud', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    const emptyList = {
      planName: 'Free',
      activeLimit: 3,
      activeCount: 0,
      draftLimit: 10,
      draftCount: 0,
      canCreate: true,
      createBlockedReason: null,
      ads: [],
    };
    await page.route(`${API}/panel/listings`, (route) => json(route, emptyList));

    await page.goto('/panel/anuncios');

    await expect(page.getByText('Tu perfil está listo, pero aún no es visible')).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('Qué necesita tu anuncio')).toBeVisible();
    await expect(page.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '0');
    await expect(page.getByRole('link', { name: /Crear desde mi perfil/ })).toBeVisible();

    const draftAd = {
      id: 5,
      profileId: 1,
      title: 'Aviso publico',
      slug: 'aviso-publico',
      status: 'DRAFT',
      city: 'Medellín',
      zoneSlug: null,
      summary: null,
      description: null,
      priceFrom: null,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: null,
      scheduleTo: null,
      coverPhotoId: null,
      coverUrl: null,
      publishedAt: null,
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [],
      serviceIds: [],
      modalityIds: [],
    };
    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        ...emptyList,
        draftCount: 1,
        ads: [{ ad: draftAd, viewsLast30Days: 0, contactClicksLast30Days: 0 }],
      }),
    );

    await page.goto('/panel/overview');

    await expect(page.getByText('Completitud del anuncio').first()).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('Tu anuncio no es visible todavía')).toBeVisible();
    await expect(page.getByRole('progressbar').first()).toHaveAttribute('aria-valuenow', '20');
    await expect(page.getByText(/Siguiente paso:/)).toBeVisible();
    await expect(page.getByRole('link', { name: /Completar y publicar/ })).toBeVisible();
  });

  test('con varios anuncios muestra todos, filtra por estado y abre el correcto', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    const baseAd = {
      profileId: 1,
      slug: 'aviso',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: null,
      scheduleTo: null,
      coverPhotoId: null,
      coverUrl: null,
      publishedAt: null,
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [],
      serviceIds: [],
      modalityIds: [],
    };

    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 1,
        draftLimit: 10,
        draftCount: 1,
        canCreate: true,
        createBlockedReason: null,
        ads: [
          {
            ad: { ...baseAd, id: 5, title: 'Publicado Uno', slug: 'publicado-uno', status: 'ACTIVE' },
            viewsLast30Days: 10,
            contactClicksLast30Days: 2,
          },
          {
            ad: { ...baseAd, id: 6, title: 'Borrador Dos', slug: 'borrador-dos', status: 'DRAFT' },
            viewsLast30Days: 0,
            contactClicksLast30Days: 0,
          },
        ],
      }),
    );

    await page.goto('/panel/anuncios');

    await expect(page.getByText('2 anuncios en total')).toBeVisible({ timeout: 15000 });
    await expect(page.getByText('Publicado Uno')).toBeVisible();
    await expect(page.getByText('Borrador Dos')).toBeVisible();

    await page.getByRole('button', { name: /Borradores/ }).click();
    await expect(page.getByText('Borrador Dos')).toBeVisible();
    await expect(page.getByText('Publicado Uno')).toHaveCount(0);
    await expect(page.getByRole('link', { name: /Continuar borrador/ })).toHaveAttribute(
      'href',
      '/panel/anuncios/6/edit',
    );

    await page.getByRole('button', { name: /Publicados/ }).click();
    await expect(page.getByText('Publicado Uno')).toBeVisible();
    await expect(page.getByText('Borrador Dos')).toHaveCount(0);
    await expect(page.getByRole('link', { name: /^Editar$/ })).toHaveAttribute(
      'href',
      '/panel/anuncios/5/edit',
    );
  });

  test('permite eliminar un anuncio con confirmacion destructiva', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    const baseAd = {
      profileId: 1,
      slug: 'aviso',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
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
    let deleted = false;
    let deleteCalls = 0;

    await page.route(`${API}/panel/listings`, (route) => {
      const ads = deleted
        ? [
            {
              ad: { ...baseAd, id: 6, title: 'Borrador Dos', slug: 'borrador-dos', status: 'DRAFT' },
              viewsLast30Days: 0,
              contactClicksLast30Days: 0,
            },
          ]
        : [
            {
              ad: { ...baseAd, id: 5, title: 'Publicado Uno', slug: 'publicado-uno', status: 'ACTIVE' },
              viewsLast30Days: 10,
              contactClicksLast30Days: 2,
            },
            {
              ad: { ...baseAd, id: 6, title: 'Borrador Dos', slug: 'borrador-dos', status: 'DRAFT' },
              viewsLast30Days: 0,
              contactClicksLast30Days: 0,
            },
          ];
      return json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: deleted ? 0 : 1,
        draftLimit: 10,
        draftCount: 1,
        canCreate: true,
        createBlockedReason: null,
        ads,
      });
    });
    await page.route(`${API}/panel/listings/5`, (route) => {
      if (route.request().method() === 'DELETE') {
        deleteCalls += 1;
        deleted = true;
        return route.fulfill({ status: 204 });
      }
      return route.fallback();
    });

    await page.goto('/panel/anuncios');
    await expect(page.getByText('Publicado Uno')).toBeVisible({ timeout: 15000 });
    await expect(page.locator('.listing-card')).toHaveCount(2);

    await page
      .locator('.listing-card', { hasText: 'Publicado Uno' })
      .getByRole('button', { name: /Eliminar/ })
      .click();
    await expect(page.getByText('¿Eliminar anuncio?')).toBeVisible();
    await expect(page.locator('.confirm-dialog')).toContainText(
      'dejará de ser visible en el directorio',
    );
    await page.locator('.confirm-dialog .cancel-btn').click();
    await expect(page.locator('.confirm-dialog')).toHaveCount(0);
    expect(deleteCalls).toBe(0);
    await expect(page.getByText('Publicado Uno')).toBeVisible();

    await page
      .locator('.listing-card', { hasText: 'Publicado Uno' })
      .getByRole('button', { name: /Eliminar/ })
      .click();
    await page.locator('.confirm-dialog .confirm-btn').click();
    await expect(page.getByText('Anuncio eliminado.')).toBeVisible({ timeout: 15000 });
    await expect(page.getByText('Publicado Uno')).toHaveCount(0);
    await expect(page.getByText('Borrador Dos')).toBeVisible();
    await expect(page.locator('.listing-card')).toHaveCount(1);
    expect(deleteCalls).toBe(1);
  });

  test('Resumen permite cambiar entre varios anuncios', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    const baseAd = {
      profileId: 1,
      slug: 'aviso',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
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

    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 1,
        draftLimit: 10,
        draftCount: 1,
        canCreate: true,
        createBlockedReason: null,
        ads: [
          {
            ad: { ...baseAd, id: 5, title: 'Publicado Uno', slug: 'publicado-uno', status: 'ACTIVE' },
            viewsLast30Days: 0,
            contactClicksLast30Days: 0,
          },
          {
            ad: { ...baseAd, id: 6, title: 'Borrador Dos', slug: 'borrador-dos', status: 'DRAFT' },
            viewsLast30Days: 0,
            contactClicksLast30Days: 0,
          },
        ],
      }),
    );

    await page.goto('/panel/overview');

    await expect(page.getByText('Tus anuncios (2) · selecciona cuál revisar')).toBeVisible({
      timeout: 15000,
    });
    const cards = page.locator('.listing-selector-card');
    await expect(cards).toHaveCount(2);

    await page.getByRole('button', { name: /Borrador Dos/ }).click();
    await expect(page).toHaveURL(/\/panel\/overview\?ad=6$/);
    await expect(page.getByRole('button', { name: /Borrador Dos/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    await expect(page.locator('.selector-current-title strong')).toHaveText('Borrador Dos');
    await expect(page.locator('.visibility-banner strong')).toContainText(
      'Tu anuncio no es visible todavía',
    );
    await expect(page.getByRole('link', { name: /Completar y publicar/ })).toHaveAttribute(
      'href',
      '/panel/anuncios/6/edit',
    );
    const profileSummary = page.locator('.profile-summary');
    await expect(profileSummary.getByRole('link', { name: 'Editar perfil' })).toBeVisible();
    await expect(profileSummary.getByRole('link', { name: 'Mis anuncios' })).toHaveCount(0);
    await expect(
      page.locator('.sidebar-nav').getByRole('link', { name: 'Mis anuncios' }),
    ).toBeVisible();
    const sidebarBrand = page.locator('.sidebar-brand');
    await expect(sidebarBrand.getByText('Panel de creador')).toBeVisible();
    await expect(sidebarBrand.locator('app-brand-logo')).toBeVisible();
    await expect(sidebarBrand.getByRole('link', { name: 'Ir al resumen del panel' })).toHaveAttribute(
      'href',
      '/panel/overview',
    );
  });

  test('las tarjetas del Resumen abren el paso y campo correctos del editor', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route('**/api/catalogs?**', (route) => json(route, []));
    await page.route('**/api/public/zones', (route) => json(route, zones));

    const ad = {
      id: 5,
      profileId: 1,
      title: 'Aviso publico',
      slug: 'aviso-publico',
      status: 'ACTIVE',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: '09:00:00',
      scheduleTo: '18:00:00',
      coverPhotoId: 11,
      coverUrl: '/uploads/e2e-ava.jpg',
      publishedAt: '2026-12-15T10:00:00Z',
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [],
      serviceIds: [],
      modalityIds: [],
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
    };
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
    await page.route(`${API}/panel/listings/5`, (route) => json(route, ad));
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) => json(route, []));

    await page.goto('/panel/overview');

    await page.locator('.section-grid .card', { hasText: 'Descripción corta' }).click();
    await expect(page).toHaveURL(/\/panel\/anuncios\/5\/edit\?step=2&focus=summary$/);
    await expect(page.getByText(/Paso 2 de 4/)).toBeVisible();
    await expect(page.locator('#section-summary textarea')).toBeFocused();

    await page.goto('/panel/overview');
    await page.locator('.section-grid .card', { hasText: 'Foto de portada' }).click();
    await expect(page).toHaveURL(/\/panel\/anuncios\/5\/edit\?step=3&focus=photos$/);
    await expect(page.getByText(/Paso 3 de 4/)).toBeVisible();

    await page.goto('/panel/overview');
    await page.locator('.section-grid .card', { hasText: 'Título' }).click();
    await expect(page).toHaveURL(/\/panel\/anuncios\/5\/edit\?step=1&focus=title$/);
    await expect(page.locator('#section-title input')).toBeFocused();
  });

  test('mantiene el anuncio seleccionado al volver del editor y al recargar', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route('**/api/catalogs?**', (route) => json(route, []));
    await page.route('**/api/public/zones', (route) => json(route, zones));

    const baseAd = {
      profileId: 1,
      slug: 'aviso',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: '09:00:00',
      scheduleTo: '18:00:00',
      coverPhotoId: 11,
      coverUrl: '/uploads/e2e-ava.jpg',
      publishedAt: '2026-12-15T10:00:00Z',
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [],
      serviceIds: [],
      modalityIds: [],
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
    };
    const published = {
      ...baseAd,
      id: 5,
      title: 'Publicado Uno',
      slug: 'publicado-uno',
      status: 'ACTIVE',
    };
    const draft = {
      ...baseAd,
      id: 6,
      title: 'Borrador Dos',
      slug: 'borrador-dos',
      status: 'DRAFT',
    };

    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 1,
        draftLimit: 10,
        draftCount: 1,
        canCreate: true,
        createBlockedReason: null,
        ads: [
          { ad: published, viewsLast30Days: 0, contactClicksLast30Days: 0 },
          { ad: draft, viewsLast30Days: 0, contactClicksLast30Days: 0 },
        ],
      }),
    );
    await page.route(`${API}/panel/listings/6`, (route) => json(route, draft));
    await page.route(`${API}/panel/listings/6/photos-candidates`, (route) => json(route, []));

    await page.goto('/panel/overview');
    await expect(page.getByRole('button', { name: /Borrador Dos/ })).toBeVisible({
      timeout: 15000,
    });
    await page.getByRole('button', { name: /Borrador Dos/ }).click();
    await expect(page).toHaveURL(/\/panel\/overview\?ad=6$/);
    await expect(page.locator('.selector-current-title strong')).toHaveText('Borrador Dos');

    await page.getByRole('link', { name: /Editar este anuncio/ }).click();
    await expect(page).toHaveURL(/\/panel\/anuncios\/6\/edit$/);
    await expect(page.getByText(/Paso 1 de 4/)).toBeVisible();

    await page.goBack();
    await expect(page).toHaveURL(/\/panel\/overview\?ad=6$/);
    await expect(page.getByRole('button', { name: /Borrador Dos/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    await expect(page.locator('.selector-current-title strong')).toHaveText('Borrador Dos');

    await page.reload();
    await expect(page.getByRole('button', { name: /Borrador Dos/ })).toHaveAttribute(
      'aria-pressed',
      'true',
      { timeout: 15000 },
    );
    await expect(page.locator('.selector-current-title strong')).toHaveText('Borrador Dos');

    await page.goto('/panel/overview?ad=999');
    await expect(page.getByRole('button', { name: /Publicado Uno/ })).toHaveAttribute(
      'aria-pressed',
      'true',
      { timeout: 15000 },
    );
    await expect(page).not.toHaveURL(/ad=999/);
  });

  test('Resumen completo ofrece vista pública y deja un solo botón de perfil', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );

    const completeAd = {
      id: 5,
      profileId: 1,
      title: 'Publicado Uno',
      slug: 'publicado-uno',
      status: 'ACTIVE',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      summary: 'Resumen',
      description: 'Descripción',
      priceFrom: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: '09:00:00',
      scheduleTo: '18:00:00',
      coverPhotoId: 11,
      coverUrl: '/uploads/e2e-ava.jpg',
      publishedAt: '2026-12-15T10:00:00Z',
      moderationReason: null,
      createdAt: '2026-12-15T10:00:00Z',
      updatedAt: '2026-12-15T10:00:00Z',
      photoIds: [11],
      serviceIds: [1],
      modalityIds: [1],
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
    };
    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 1,
        draftLimit: 10,
        draftCount: 0,
        canCreate: true,
        createBlockedReason: null,
        ads: [{ ad: completeAd, viewsLast30Days: 0, contactClicksLast30Days: 0 }],
      }),
    );

    await page.goto('/panel/overview');

    await expect(page.getByText('Completitud del anuncio').first()).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByRole('progressbar').first()).toHaveAttribute('aria-valuenow', '100');
    const banner = page.locator('.visibility-banner');
    await expect(banner.getByRole('link', { name: 'Ver como visitante' })).toHaveAttribute(
      'href',
      '/preview/listings/5',
    );

    const profileSummary = page.locator('.profile-summary');
    await expect(profileSummary.getByRole('link', { name: 'Editar perfil' })).toBeVisible();
    await expect(profileSummary.getByRole('link', { name: 'Mis anuncios' })).toHaveCount(0);
    await expect(
      page.locator('.sidebar-nav').getByRole('link', { name: 'Mis anuncios' }),
    ).toBeVisible();
    await expect(page.locator('.listing-selector')).toHaveCount(0);
  });

  test('un anuncio publicado guarda sin pasar a revision y recupera borrador local', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);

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

    let putCount = 0;
    let lastPut: Record<string, unknown> | null = null;

    await page.addInitScript(() => {
      localStorage.setItem(
        'ss.adDraft.10.1.5',
        JSON.stringify({
          savedAt: '2026-12-15T11:00:00Z',
          payload: { summary: 'Borrador local recuperado' },
        }),
      );
    });

    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/subscriptions/me`, (route) => json(route, subscriptionDto));
    await page.route(`${API}/public/zones`, (route) => json(route, zones));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));
    await page.route(`${API}/panel/notifications/weekly`, (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) =>
      json(route, [approvedCandidate]),
    );
    await page.route(`${API}/panel/listings/5`, async (route) => {
      if (route.request().method() === 'PUT') {
        putCount += 1;
        lastPut = route.request().postDataJSON() as Record<string, unknown>;
        await json(route, { ...activeAd, ...lastPut, status: 'ACTIVE' });
        return;
      }
      await json(route, activeAd);
    });

    await page.goto('/panel/anuncios/5/edit');
    await expect(page.getByText('¿Recuperar cambios sin guardar?')).toBeVisible({
      timeout: 15000,
    });
    await page.locator('.confirm-dialog .confirm-btn').click();
    await expect(page.locator('.confirm-dialog')).toHaveCount(0);
    await expect(page.getByRole('heading', { name: /Editar anuncio: Aviso publico/ })).toBeVisible();
    await page.getByRole('button', { name: /Siguiente/ }).click();
    await expect(page.getByText('Paso 2 de 4')).toBeVisible();
    await expect(page.locator('.listing-step textarea').first()).toHaveValue('Borrador local recuperado');

    await page.locator('.listing-step textarea').first().fill('Descripción actualizada');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByText('Cambios guardados. Tu anuncio sigue publicado.')).toBeVisible({
      timeout: 15000,
    });
    await expect(page.locator('.confirm-dialog')).toHaveCount(0);
    expect(putCount).toBe(1);
    expect(lastPut?.['summary']).toBe('Descripción actualizada');
  });
});

