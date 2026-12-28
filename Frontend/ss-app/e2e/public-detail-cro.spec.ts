import { expect, test } from './fixtures/test';
import { json, mockApiFallback } from './fixtures/api';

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
    { id: 1, url: '/uploads/photo1.png', isCover: true, sortOrder: 0, photosVerified: true },
    { id: 2, url: '/uploads/photo2.png', isCover: false, sortOrder: 1, photosVerified: false },
  ],
};

async function mockDetail(page: import('@playwright/test').Page) {
  await mockApiFallback(page);
  await page.route(`${API}/public/listings/by-profile/99999`, (route) => json(route, publicDetail));
  await page.route(`${API}/public/listings/slug/aviso-publico`, (route) => json(route, publicDetail));
  await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));
  await page.route(`${API}/public/listings/55/gallery-view`, (route) => json(route, {}));
}

test.describe('Detalle público del anuncio - CRO y confianza', () => {
  test('desktop: el CTA de WhatsApp es visible sin scroll y hay un solo primario', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 800 });
    await mockDetail(page);

    await page.goto('/profiles/99999');
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Aviso publico');

    const cta = page.locator('.public-contact-button.whatsapp');
    await expect(cta).toHaveCount(1);
    await expect(cta).toBeVisible();
    await expect(cta).toHaveAttribute('href', /listings\/55\/contact\?channel=WHATSAPP/);
    await expect(cta).toContainText('Escribir por WhatsApp');

    const box = await cta.boundingBox();
    expect(box).not.toBeNull();
    expect(box!.y + box!.height).toBeLessThanOrEqual(800);

    await expect(page.locator('.mobile-contact-bar')).toBeHidden();
    await expect(page.locator('.public-contact-button.telegram')).toHaveCount(1);
    await expect(page.getByText('Disponible ahora')).toBeVisible();
    await expect(page.locator('.listing-seals .seal-button')).toHaveCount(2);
    await expect(page.getByText('Gratis y sin registro')).toBeVisible();

    // La portada es un retrato 4:5 a la izquierda y el contenido va a la derecha
    const media = await page.locator('.hero-media').boundingBox();
    const body = await page.locator('.hero-body').boundingBox();
    expect(media).not.toBeNull();
    expect(body).not.toBeNull();
    expect(media!.width / media!.height).toBeGreaterThan(0.76);
    expect(media!.width / media!.height).toBeLessThan(0.84);
    expect(media!.x + media!.width).toBeLessThanOrEqual(body!.x + 1);
  });

  test('los sellos abren una hoja explicativa sin salir de la ficha', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 800 });
    await mockDetail(page);

    await page.goto('/profiles/99999');
    await page.locator('.listing-seals .seal-button').first().click();

    const sheet = page.getByRole('dialog', { name: 'Identidad verificada' });
    await expect(sheet).toBeVisible();
    await expect(sheet).toContainText('documento oficial');
    await expect(page).toHaveURL(/\/medellin\/el-poblado\/aviso-publico$/);

    await page.keyboard.press('Escape');
    await expect(sheet).toHaveCount(0);
  });

  test('mobile: reporte con motivos, aviso de urgencia para menores y envío', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    const reports: unknown[] = [];
    await mockDetail(page);
    await page.route(`${API}/public/listings/55/report`, (route) => {
      reports.push(route.request().postDataJSON());
      return json(route, {}, 201);
    });

    await page.goto('/profiles/99999');

    // En móvil la portada es un retrato 4:5 a ancho completo y la acción
    // siempre visible es la barra fija inferior.
    await expect(page.locator('.hero-media')).toBeVisible();
    const media = await page.locator('.hero-media').boundingBox();
    expect(media).not.toBeNull();
    expect(media!.width / media!.height).toBeGreaterThan(0.76);
    expect(media!.width / media!.height).toBeLessThan(0.84);

    const inlineCta = page.locator('.public-contact-button.whatsapp');
    await expect(inlineCta).toHaveCount(1);

    const bar = page.locator('.mobile-contact-bar');
    await expect(bar).toBeVisible();
    await expect(bar.getByRole('link', { name: 'Escribir por WhatsApp' })).toHaveAttribute(
      'href',
      /listings\/55\/contact\?channel=WHATSAPP/,
    );

    await page.getByRole('button', { name: 'Reportar este anuncio' }).click();
    const dialog = page.getByRole('dialog', { name: '¿Qué ocurre con este anuncio?' });
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('button', { name: 'Enviar reporte' })).toBeDisabled();

    await dialog.getByRole('button', { name: 'Menor de edad' }).click();
    await expect(dialog.getByRole('alert')).toContainText('menor de edad');
    await expect(dialog.getByRole('alert')).toContainText('mismo día');

    await dialog.getByRole('button', { name: 'Otro', exact: true }).click();
    await expect(dialog.getByRole('button', { name: 'Enviar reporte' })).toBeDisabled();
    await dialog.getByLabel('Cuéntanos qué pasa').fill('Fotos robadas de otra persona');
    await dialog.getByRole('button', { name: 'Enviar reporte' }).click();

    await expect(dialog).toHaveCount(0);
    await expect(page.getByText('Reporte enviado. Gracias.')).toBeVisible();
    expect(reports).toEqual([
      { reason: 'Otro', details: 'Fotos robadas de otra persona' },
    ]);
  });

  test('carril horizontal: 15 fotos no alargan la ficha y "Ver todas" abre el visor', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1280, height: 800 });
    const photos = Array.from({ length: 15 }, (_, index) => ({
      id: index + 1,
      url: `/uploads/p${index + 1}.png`,
      isCover: index === 0,
      sortOrder: index,
      photosVerified: index === 0,
    }));
    const detail = { ...publicDetail, photos };
    await mockApiFallback(page);
    await page.route(`${API}/public/listings/by-profile/99999`, (route) => json(route, detail));
    await page.route(`${API}/public/listings/slug/aviso-publico`, (route) => json(route, detail));
    await page.route(`${API}/public/listings/55/view`, (route) => json(route, {}));
    await page.route(`${API}/public/listings/55/gallery-view`, (route) => json(route, {}));
    await page.route('**/uploads/**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'image/svg+xml',
        body: '<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"></svg>',
      }),
    );

    await page.goto('/profiles/99999');
    const track = page.locator('.gallery-track');
    await expect(track).toBeVisible();
    await expect(page.locator('.gallery-tile')).toHaveCount(14);
    await expect(page.getByText('15 fotos en total')).toBeVisible();

    const dims = await track.evaluate((el) => ({
      scrollWidth: el.scrollWidth,
      clientWidth: el.clientWidth,
      height: el.getBoundingClientRect().height,
    }));
    expect(dims.scrollWidth).toBeGreaterThan(dims.clientWidth);
    expect(dims.height).toBeLessThanOrEqual(420);

    await expect(page.locator('.gallery-position')).toHaveText('1 / 14');
    await expect(page.locator('.gallery-arrow').first()).toBeDisabled();
    await page.locator('.gallery-arrow').last().click();
    await expect(page.locator('.gallery-position')).toHaveText('2 / 14');

    await page.getByRole('button', { name: /Ver todas las fotos/ }).click();
    await expect(page.locator('.photo-lightbox')).toBeVisible();
    await expect(page.locator('.lightbox-counter')).toHaveText('1 / 15');
    await page.keyboard.press('Escape');
    await expect(page.locator('.photo-lightbox')).toHaveCount(0);
  });

  test('EN: toda la ficha cambia de idioma, incluido el reporte y el documento', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 800 });
    await mockDetail(page);

    await page.goto('/profiles/99999');
    await page.getByRole('button', { name: 'EN', exact: true }).click();

    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
    await expect(page.getByRole('heading', { name: 'Description' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Report this ad' })).toBeVisible();

    await page.getByRole('button', { name: 'Report this ad' }).click();
    const dialog = page.getByRole('dialog', { name: 'What is wrong with this ad?' });
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('button', { name: 'Underage' })).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
  });
});
