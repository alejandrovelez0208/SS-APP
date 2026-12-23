import { expect, test } from './fixtures/test';
import { adminUser, json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const publicDetail = {
  id: 99999,
  adId: 55,
  profileName: 'Aviso publico',
  profileAlias: 'Sofia',
  adTitle: 'Aviso publico',
  coverUrl: '/uploads/photo1.png',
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
  city: 'Medellin',
  country: 'Colombia',
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  phoneCountryCode: '+57',
  phoneNumber: '3000000000',
  website: null,
  contactInstructions: 'Llamadas solo después de 6 p. m. No enviar SMS.',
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
  city: 'MedellÃ­n',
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
    await page.route(`${API}/public/listings/by-profile/99999`, (route) => json(route, publicDetail));
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      json(route, publicDetail),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));
    let galleryOpenCalls = 0;
    await page.route(`${API}/public/listings/55/gallery-view`, (route) => {
      galleryOpenCalls += 1;
      return json(route, {});
    });

    await page.goto('/profiles/99999');

    await expect(page).toHaveURL(/\/medellin\/el-poblado\/aviso-publico$/);
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Aviso publico');
    await expect(page.getByRole('link', { name: /Ver perfil de Sofia/ })).toHaveAttribute(
      'href',
      '/perfil/99999',
    );

    const titleSpacing = await page.evaluate(() => {
      const heading = document.querySelector<HTMLElement>('.listing-title h1');
      const headline = document.querySelector<HTMLElement>('.listing-headline');
      if (!heading || !headline) {
        return null;
      }
      const headingStyle = getComputedStyle(heading);
      const headingRect = heading.getBoundingClientRect();
      const headlineRect = headline.getBoundingClientRect();
      return {
        fontSize: Number.parseFloat(headingStyle.fontSize),
        lineHeight: Number.parseFloat(headingStyle.lineHeight),
        gap: headlineRect.top - headingRect.bottom,
      };
    });
    expect(titleSpacing).not.toBeNull();
    expect(titleSpacing!.lineHeight).toBeGreaterThanOrEqual(titleSpacing!.fontSize * 1.05);
    expect(titleSpacing!.gap).toBeGreaterThanOrEqual(8);

    await expect(page.getByText('Foto verificada')).toHaveCount(1);
    await expect(page.getByText('Mayor de edad verificado')).toHaveCount(0);
    await expect(page.getByText('Identidad verificada')).toBeVisible();
    await expect(page.getByText('Fotos verificadas')).toBeVisible();
    await expect(page.getByText('Video revisado')).toBeVisible();
    await expect(page.locator('.listing-video video')).toHaveCount(1);
    await expect(page.getByText('Instrucciones de contacto')).toBeVisible();
    await expect(
      page.getByText('Llamadas solo después de 6 p. m. No enviar SMS.'),
    ).toBeVisible();
    await expect(page.getByText(/Sin reportes en los .* 12 meses/)).toBeVisible();
    await expect(page.locator('.public-contact-button.whatsapp')).toHaveAttribute(
      'href',
      /listings\/55\/contact\?channel=WHATSAPP/,
    );
    await expect(page.locator('.public-contact-button.telegram')).toHaveAttribute(
      'href',
      /listings\/55\/contact\?channel=TELEGRAM/,
    );
    await expect(page.getByText('Disponible ahora')).toBeVisible();
    await expect(page.locator('.public-location')).toHaveText('Medellin');

    await expect(page.locator('.gallery-tile')).toHaveCount(1);
    await page.locator('.hero-cover-button').click();
    await expect(page.locator('.photo-lightbox')).toBeVisible();
    await expect(page.locator('.lightbox-counter')).toHaveText('1 / 2');
    await expect.poll(() => galleryOpenCalls).toBe(1);
    await page.keyboard.press('ArrowRight');
    await expect(page.locator('.lightbox-counter')).toHaveText('2 / 2');
    await page.keyboard.press('Escape');
    await expect(page.locator('.photo-lightbox')).toHaveCount(0);

    await page.getByRole('button', { name: 'EN', exact: true }).click();
    await expect(page.getByRole('heading', { name: 'Description' })).toBeVisible();
    await expect(page.getByText('English headline')).toBeVisible();
    await expect(page.getByText('Short English bio')).toBeVisible();
  });

  test('el detalle publico no desborda en movil (360px)', async ({ page }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    await mockApiFallback(page);
    await page.route(`${API}/public/listings/by-profile/99999`, (route) => json(route, publicDetail));
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      json(route, publicDetail),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));

    await page.goto('/profiles/99999');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible({ timeout: 15000 });

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - window.innerWidth,
    );
    expect(overflow).toBeLessThanOrEqual(1);
  });

  test('el listado filtra por Disponibles ahora sin alterar el orden', async ({ page }) => {
    await mockApiFallback(page);
    const longTitle = 'Aviso público con un título largo que debe bajar completo sin recortarse';
    const longSummary =
      'Descripción extensa que debe mostrarse completa en varias líneas sin usar puntos suspensivos ni recortar ninguna parte del texto del perfil.';
    const pageDto = {
      content: [
        {
          id: 1,
          profileName: longTitle,
          headline: longSummary,
          age: 27,
          city: 'MedellÃ­n',
          country: 'Colombia',
          coverUrl: '/uploads/photo1.png',
          slug: 'aviso-publico',
          zoneSlug: 'el-poblado',
          verificationLevel: 'IDENTITY_VERIFIED',
          verified: true,
          availableNow: true,
          featured: true,
          newAd: true,
          coverPhotosVerified: true,
          services: ['Dinner', 'Travel'],
          basicRate: 250000,
          currency: 'COP',
        },
      ],
      totalElements: 1,
      totalPages: 1,
      page: 0,
      size: 12,
    };
    await page.route('**/api/public/listings?**', (route) => json(route, pageDto));
    await page.route(`${API}/public/zones`, (route) => json(route, []));
    await page.route('**/uploads/photo1.png', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'image/svg+xml',
        body: '<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"></svg>',
      }),
    );

    await page.goto('/profiles');

    await expect(page.getByText('Disponible ahora').first()).toBeVisible();
    await expect(page.getByText('Verificada')).toBeVisible();
    await expect(page.getByText('Destacada')).toBeVisible();
    await expect(page.getByText('Nueva', { exact: true })).toBeVisible();
    await expect(page.locator('.card-price').first()).toBeVisible();
    await expect(page.locator('.profile-card a[href*="wa.me"]')).toHaveCount(0);
    await expect(page.locator('.profile-card a[href^="tel:"]')).toHaveCount(0);
    await expect(page.locator('.card-overlay')).toHaveCount(0);
    await expect(page.locator('.card-body .card-title')).toHaveText(longTitle);
    await expect(page.locator('.card-summary')).toHaveText(longSummary);
    const columns = await page.locator('.profile-grid').evaluate((el) =>
      getComputedStyle(el).gridTemplateColumns.split(' ').length,
    );
    expect(columns).toBe(4);
    const cardMetrics = await page.locator('.profile-card').first().evaluate((card) => {
      const cardRect = card.getBoundingClientRect();
      const media = card.querySelector<HTMLElement>('.card-media');
      const mediaRect = media?.getBoundingClientRect();
      const body = card.querySelector<HTMLElement>('.card-body');
      const img = card.querySelector<HTMLElement>('.card-media img');
      const title = card.querySelector<HTMLElement>('.card-body .card-title');
      const summary = card.querySelector<HTMLElement>('.card-summary');
      const titleStyle = title ? getComputedStyle(title) : null;
      const summaryStyle = summary ? getComputedStyle(summary) : null;
      return {
        cardWidth: cardRect.width,
        cardHeight: cardRect.height,
        mediaHeight: mediaRect?.height ?? 0,
        mediaRatio: mediaRect ? mediaRect.width / mediaRect.height : 0,
        bodyScrollHeight: body?.scrollHeight ?? 0,
        bodyClientHeight: body?.clientHeight ?? 0,
        tagsInBody: !!body?.querySelector('.card-tags'),
        objectPosition: img ? getComputedStyle(img).objectPosition : '',
        titleText: title?.textContent?.trim() ?? '',
        titleHeight: title?.getBoundingClientRect().height ?? 0,
        titleFontSize: titleStyle ? Number.parseFloat(titleStyle.fontSize) : 0,
        titleWrap: titleStyle?.whiteSpace ?? '',
        titleOverflow: titleStyle?.overflow ?? '',
        titleTextOverflow: titleStyle?.textOverflow ?? '',
        titleClamp: titleStyle?.webkitLineClamp ?? '',
        summaryText: summary?.textContent?.trim() ?? '',
        summaryHeight: summary?.getBoundingClientRect().height ?? 0,
        summaryLineHeight: summaryStyle ? Number.parseFloat(summaryStyle.lineHeight) : 0,
        summaryClamp: summaryStyle?.webkitLineClamp ?? '',
        summaryOverflow: summaryStyle?.overflow ?? '',
      };
    });
    expect(cardMetrics.cardWidth).toBeGreaterThan(280);
    expect(cardMetrics.mediaRatio).toBeGreaterThan(0.7);
    expect(cardMetrics.mediaRatio).toBeLessThan(0.8);
    expect(cardMetrics.cardHeight).toBeGreaterThan(cardMetrics.mediaHeight + 10);
    expect(cardMetrics.tagsInBody).toBe(true);
    expect(cardMetrics.bodyScrollHeight).toBeLessThanOrEqual(cardMetrics.bodyClientHeight + 1);
    expect(cardMetrics.objectPosition).toBe('50% 0%');
    expect(cardMetrics.titleText).toBe(longTitle);
    expect(cardMetrics.titleWrap).toBe('normal');
    expect(cardMetrics.titleOverflow).toBe('visible');
    expect(cardMetrics.titleTextOverflow).toBe('clip');
    expect(cardMetrics.titleClamp).toBe('none');
    expect(cardMetrics.titleHeight).toBeGreaterThan(cardMetrics.titleFontSize * 1.4);
    expect(cardMetrics.summaryText).toBe(longSummary);
    expect(cardMetrics.summaryClamp).toBe('none');
    expect(cardMetrics.summaryOverflow).toBe('visible');
    expect(cardMetrics.summaryHeight).toBeGreaterThan(cardMetrics.summaryLineHeight * 2);
    await page.setViewportSize({ width: 1440, height: 900 });
    const wideCardWidth = await page
      .locator('.profile-card')
      .first()
      .evaluate((el) => el.getBoundingClientRect().width);
    expect(wideCardWidth).toBeGreaterThan(320);
    await page.setViewportSize({ width: 900, height: 800 });
    const tabletColumns = await page.locator('.profile-grid').evaluate((el) =>
      getComputedStyle(el).gridTemplateColumns.split(' ').length,
    );
    expect(tabletColumns).toBe(2);
    await page.setViewportSize({ width: 500, height: 800 });
    const mobileColumns = await page.locator('.profile-grid').evaluate((el) =>
      getComputedStyle(el).gridTemplateColumns.split(' ').length,
    );
    expect(mobileColumns).toBe(1);
    await page.setViewportSize({ width: 1280, height: 800 });
    const requestPromise = page.waitForRequest((request) =>
      request.url().includes('availableNow=true'),
    );
    await page.getByRole('button', { name: /Disponibles ahora/ }).click();
    await requestPromise;
  });
});

const adDto = {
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

test.describe('Panel - Mis anuncios (RF-30, RF-34)', () => {
  test('lista anuncios con plan y publicar sin edad redirige a verificacion', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/panel/listings`, (route) =>
      json(route, {
        planName: 'Free',
        activeLimit: 3,
        activeCount: 0,
        draftLimit: 10,
        draftCount: 1,
        canCreate: true,
        createBlockedReason: null,
        ads: [{ ad: adDto, viewsLast30Days: 2, contactClicksLast30Days: 1 }],
      }),
    );
    await page.route(`${API}/panel/listings/5/publish`, (route) =>
      json(route, { error: 'Verifica tu edad antes de publicar este anuncio' }, 422),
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

    await page.goto('/panel/anuncios');

    await expect(page.getByRole('heading', { name: 'Mis anuncios' })).toBeVisible({ timeout: 15000 });
    await expect(page.getByText('Plan Free: 0 de 3 anuncios activos')).toBeVisible();
    await expect(page.getByText('Aviso publico')).toBeVisible();
    await expect(page.getByText('Borrador', { exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: /Crear anuncio/ })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Continuar borrador', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: /Duplicar/ })).toBeVisible();

    await page.getByRole('button', { name: /^Publicar$/ }).click();

    await expect(page).toHaveURL(/\/panel\/verification$/);
    await expect(page.getByRole('heading', { name: 'Verificación de identidad' })).toBeVisible();
    await expect(page.getByText('Antes de verificar')).toBeVisible();
  });

  test('el asistente valida el titulo vacio antes de avanzar', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
    await page.route(`${API}/public/zones`, (route) => json(route, []));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));

    await page.goto('/panel/anuncios/new');
    await expect(page.getByRole('heading', { name: 'Crear anuncio' })).toBeVisible({ timeout: 15000 });

    await page.getByRole('button', { name: /Siguiente/ }).click();
    await expect(page.getByText('Paso 1 de 4')).toBeVisible();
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






