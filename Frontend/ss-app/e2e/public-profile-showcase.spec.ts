import { expect, test } from './fixtures/test';
import { json, mockApiFallback, publicProfilePage } from './fixtures/api';

const API = 'http://localhost:8080/api';

const adDetail = {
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
  headline: 'Headline',
  aboutShort: 'Descripcion corta',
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
  availableNow: false,
  video: { id: 3, url: '/uploads/video.mp4', durationSeconds: 8 },
  services: ['Dinner'],
  departures: [],
  channels: ['Whatsapp'],
  modalities: ['Own place'],
  photos: [
    { id: 1, url: '/uploads/photo1.png', isCover: true, sortOrder: 0, photosVerified: true },
    { id: 2, url: '/uploads/photo2.png', isCover: false, sortOrder: 1, photosVerified: false },
    { id: 3, url: '/uploads/photo3.png', isCover: false, sortOrder: 2, photosVerified: false },
  ],
};

const showcasePhotos = Array.from({ length: 10 }, (_, index) => ({
  id: index + 1,
  url: `/uploads/profile-photo-${index + 1}.png`,
  isCover: index === 0,
  sortOrder: index,
  photosVerified: index === 0,
}));

const showcase = {
  id: 99999,
  profileAlias: 'Sofia',
  age: 27,
  gender: 'FEMALE',
  hairColor: 'Brown',
  heightCm: 170,
  weightKg: 58,
  orientation: 'HETEROSEXUAL',
  bustCm: 90,
  waistCm: 65,
  hipsCm: 95,
  country: 'Colombia',
  nationality: 'Colombiana',
  website: 'https://sofia.example',
  contactInstructions: 'Llamadas solo después de 6 p. m. No enviar SMS.',
  channels: ['WhatsApp', 'Telegram'],
  verificationLevel: 'IDENTITY_VERIFIED',
  photosVerified: true,
  ageVerifiedAt: '2026-12-01T10:00:00Z',
  identityVerifiedAt: '2026-12-02T10:00:00Z',
  photosVerifiedAt: '2026-12-03T10:00:00Z',
  cleanHistory: true,
  video: { id: 3, url: '/uploads/video.mp4', durationSeconds: 8 },
  photos: showcasePhotos,
};

test.describe('Ficha pública del perfil separada del anuncio', () => {
  test('el anuncio muestra solo sus fotos seleccionadas y enlaza al perfil con galería completa', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.route(`${API}/public/listings/by-profile/99999`, (route) =>
      json(route, adDetail),
    );
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      json(route, adDetail),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));
    await page.route(`${API}/public/listings/55/gallery-view`, (route) => json(route, {}));
    await page.route(`${API}/public/profiles/99999/showcase`, (route) =>
      json(route, showcase),
    );
    let profileGalleryCalls = 0;
    await page.route(`${API}/public/profiles/99999/showcase/gallery-view`, (route) => {
      profileGalleryCalls += 1;
      return json(route, {});
    });

    await page.goto('/profiles/99999');

    await expect(page.getByRole('heading', { level: 1 })).toContainText('Aviso publico');
    await expect(page.getByRole('link', { name: /Ver perfil de Sofia/ })).toBeVisible();
    await expect(page.locator('.gallery-tile')).toHaveCount(2);
    await expect(page.locator('.hero-cover-button')).toBeVisible();
    await expect(page.locator('.listing-video video')).toHaveCount(1);

    await page.getByRole('link', { name: /Ver perfil de Sofia/ }).click();

    await expect(page).toHaveURL(/\/perfil\/99999$/);
    await expect(page.getByText('Fotos del perfil')).toBeVisible();
    await expect(page.getByText('Identidad verificada')).toBeVisible();
    await expect(page.getByText('Mayor de edad verificado')).toHaveCount(0);
    await expect(page.locator('.hero-meta').getByText('Colombia', { exact: true })).toHaveCount(0);
    await expect(page.locator('.showcase-gallery-grid .gallery-tile')).toHaveCount(10);
    await expect(page.getByText('Datos personales')).toBeVisible();
    await expect(page.getByText('Llamadas solo después de 6 p. m. No enviar SMS.')).toBeVisible();
    await expect(page.getByText('Nacionalidad')).toBeVisible();
    await expect(page.locator('dd', { hasText: 'Colombiana' })).toBeVisible();
    await expect(page.locator('.listing-video video')).toHaveCount(1);
    await expect(
      page.locator('.showcase-contact').getByRole('link', { name: /Contactar por WhatsApp/ }),
    ).toHaveAttribute(
      'href',
      /\/api\/public\/profiles\/99999\/showcase\/contact\?channel=WHATSAPP$/,
    );
    await expect(
      page.locator('.showcase-contact').getByRole('link', { name: /Contactar por Telegram/ }),
    ).toHaveAttribute(
      'href',
      /\/api\/public\/profiles\/99999\/showcase\/contact\?channel=TELEGRAM$/,
    );

    await page.locator('.showcase-gallery-grid .gallery-tile').first().click();
    await expect(page.locator('.photo-lightbox')).toBeVisible();
    await expect(page.locator('.lightbox-counter')).toHaveText('1 / 10');
    await expect.poll(() => profileGalleryCalls).toBe(1);
    await page.keyboard.press('ArrowRight');
    await expect(page.locator('.lightbox-counter')).toHaveText('2 / 10');
    await page.keyboard.press('Escape');
    await expect(page.locator('.photo-lightbox')).toHaveCount(0);
  });

  test('un anuncio con una sola foto usada como portada también la muestra en Galería', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.route(`${API}/public/listings/by-profile/99999`, (route) =>
      json(route, {
        ...adDetail,
        photos: [
          { id: 1, url: '/uploads/photo1.png', isCover: true, sortOrder: 0, photosVerified: true },
        ],
      }),
    );
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      json(route, {
        ...adDetail,
        photos: [
          { id: 1, url: '/uploads/photo1.png', isCover: true, sortOrder: 0, photosVerified: true },
        ],
      }),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));

    await page.goto('/profiles/99999');

    await expect(page.locator('.hero-cover-button')).toBeVisible();
    await expect(page.locator('.profile-gallery .gallery-tile')).toHaveCount(1);
    await expect(page.locator('.profile-gallery .gallery-tile img')).toHaveAttribute(
      'src',
      /\/uploads\/photo1\.png$/,
    );
  });

  test('mantiene el logo en la misma posición y cerca del borde izquierdo en catálogo, anuncio y perfil', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route(`${API}/public/listings/by-profile/99999`, (route) =>
      json(route, adDetail),
    );
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) =>
      json(route, adDetail),
    );
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));
    await page.route(`${API}/public/profiles/99999/showcase`, (route) =>
      json(route, showcase),
    );

    const brandBox = async () => {
      const box = await page.locator('app-public-header .public-brand').boundingBox();
      expect(box).not.toBeNull();
      return box!;
    };

    await page.goto('/profiles');
    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    const catalogBox = await brandBox();
    expect(catalogBox.x).toBeLessThanOrEqual(24);

    await page.goto('/profiles/99999');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    const detailBox = await brandBox();
    expect(Math.abs(detailBox.x - catalogBox.x)).toBeLessThanOrEqual(1);
    expect(Math.abs(detailBox.y - catalogBox.y)).toBeLessThanOrEqual(1);

    await page.goto('/perfil/99999');
    await expect(page.getByRole('heading', { name: 'Sofia' })).toBeVisible();
    const profileBox = await brandBox();
    expect(Math.abs(profileBox.x - catalogBox.x)).toBeLessThanOrEqual(1);
    expect(Math.abs(profileBox.y - catalogBox.y)).toBeLessThanOrEqual(1);
  });

  test('la ficha del perfil es responsive en móvil', async ({ page }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    await mockApiFallback(page);
    await page.route(`${API}/public/profiles/99999/showcase`, (route) =>
      json(route, showcase),
    );

    await page.goto('/perfil/99999');
    await expect(page.getByRole('heading', { name: 'Sofia' })).toBeVisible({ timeout: 15000 });

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - window.innerWidth,
    );
    expect(overflow).toBeLessThanOrEqual(1);
    const columns = await page.locator('.gallery-grid').evaluate((el) =>
      getComputedStyle(el).gridTemplateColumns.split(' ').length,
    );
    expect(columns).toBe(2);
  });
});
