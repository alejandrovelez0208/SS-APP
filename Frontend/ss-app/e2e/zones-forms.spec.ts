import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const activeZones = [
  {
    id: 1,
    slug: 'el-poblado',
    name: 'El Poblado',
    city: 'Medellín',
    citySlug: 'medellin',
    profileCount: 4,
  },
];

const hiddenZoneAd = {
  id: 5,
  profileId: 1,
  title: 'Aviso en zona oculta',
  slug: 'aviso-en-zona-oculta',
  status: 'DRAFT',
  city: 'Medellín',
  zoneSlug: 'laureles-estadio',
  summary: 'Resumen',
  description: 'Descripción',
  priceFrom: 250000,
  currency: 'COP',
  availableAllDay: true,
  scheduleFrom: null,
  scheduleTo: null,
  coverPhotoId: 11,
  coverUrl: '/uploads/e2e-ava.jpg',
  publishedAt: null,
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

test.describe('Zonas en el formulario de anuncio', () => {
  test('una zona oculta no aparece en el selector y exige cambiarla antes de guardar', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/public/zones`, (route) => json(route, activeZones));
    await page.route(`${API}/catalogs?**`, (route) => json(route, []));
    await page.route(`${API}/panel/listings/5`, async (route) => {
      if (route.request().method() === 'PUT') {
        const body = route.request().postDataJSON() as Record<string, unknown>;
        await json(route, { ...hiddenZoneAd, ...body });
        return;
      }
      await json(route, hiddenZoneAd);
    });
    await page.route(`${API}/panel/listings/5/photos-candidates`, (route) =>
      json(route, [approvedCandidate]),
    );

    await page.goto('/panel/anuncios/5/edit');
    await expect(page.getByRole('heading', { name: /Editar anuncio/ })).toBeVisible({
      timeout: 15000,
    });

    const zoneSelect = page.locator('#section-zone select');
    await expect(zoneSelect.locator('option')).toContainText([
      'Selecciona una zona',
      'Laureles Estadio (zona oculta)',
      'El Poblado · Medellín',
    ]);
    await expect(page.getByText('La zona actual está oculta. Elige una zona activa')).toBeVisible();

    await page.getByRole('button', { name: /Siguiente/ }).click();
    await expect(
      page.locator('.validation-error').getByText('La zona seleccionada ya no está disponible. Elige otra zona.'),
    ).toBeVisible();
    await expect(page.getByText('Paso 1 de 4')).toBeVisible();

    let savedZone = '';
    await page.route(`${API}/panel/listings/5`, async (route) => {
      if (route.request().method() === 'PUT') {
        const body = route.request().postDataJSON() as Record<string, unknown>;
        savedZone = String(body['zoneSlug'] ?? '');
        await json(route, { ...hiddenZoneAd, ...body });
        return;
      }
      await json(route, hiddenZoneAd);
    });

    await zoneSelect.selectOption('el-poblado');
    await page.getByRole('button', { name: /Siguiente/ }).click();

    await expect.poll(() => savedZone).toBe('el-poblado');
    await expect(page.getByText('Paso 2 de 4')).toBeVisible();
  });
});
