import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const profileDto = {
  id: 1,
  profileName: 'Carmencita',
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
  photos: [
    {
      id: 11,
      url: '/uploads/cover.jpg',
      isCover: true,
      sortOrder: 0,
      moderationStatus: 'PENDING',
      rejectionReason: null,
    },
    {
      id: 12,
      url: '/uploads/second.jpg',
      isCover: false,
      sortOrder: 1,
      moderationStatus: 'APPROVED',
      rejectionReason: null,
    },
  ],
};

const secondProfileDto = {
  ...profileDto,
  id: 2,
  profileName: 'Esperanza',
  nationality: 'Argentina',
  complete: false,
  photos: [],
};

const agencyUser = {
  ...memberUser,
  profileId: 2,
  accountType: 'AGENCY',
};

async function mockPanelProfileRoutes(
  page: Parameters<typeof mockApiFallback>[0],
  profiles = [profileDto],
): Promise<void> {
  await mockApiFallback(page);
  await page.route(`${API}/subscriptions/me`, (route) =>
    json(route, {
      planCode: 'AGENCY',
      planName: 'Agency',
      status: 'ACTIVE',
      monthlyPriceCop: 0,
      maxProfiles: 3,
      includedBoosts: 0,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    }),
  );
  await page.route(`${API}/profiles`, (route) => json(route, profiles));
  await page.route('**/api/profiles/readiness**', (route) =>
    json(route, {
      visible: true,
      zoneVisible: true,
      blockers: [],
      recommendations: [],
      steps: [],
      completeness: 100,
      adId: 1,
    }),
  );
  await page.route('**/api/profile-transfers/**', (route) => json(route, []));
  await page.route('**/api/catalogs?**', (route) => json(route, []));
  await page.route('**/api/public/zones', (route) => json(route, []));
  await page.route('**/api/public/reference/nationalities', (route) =>
    json(route, {
      data: {
        objects: [
          { names: { common: 'Colombia' }, codes: { alpha_2: 'CO' } },
          { names: { common: 'Argentina' }, codes: { alpha_2: 'AR' } },
        ],
      },
    }),
  );
  await page.route('**/api/panel/notifications/weekly', (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
  );
}

test.describe('Panel - Mi perfil', () => {
  test('muestra alias, nacionalidad, Colombia/+57, hints y badges de fotos sin solaparse', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 900 });
    await seedSession(page, memberUser);
    await mockPanelProfileRoutes(page);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));

    await page.goto('/panel/profiles/1');

    await expect(page.getByLabel('Alias público del perfil')).toHaveValue('Carmencita', {
      timeout: 15000,
    });
    await expect(page.getByText('Disponible solo para Colombia por ahora.')).toBeVisible();
    await expect(page.locator('input[disabled]')).toHaveValue('Colombia');
    await expect(
      page
        .locator('mat-form-field')
        .filter({ hasText: 'Nacionalidad' })
        .locator('.mat-mdc-select-value-text'),
    ).toHaveText('Colombia');

    const hintLayout = await page.evaluate(() => {
      const fields = Array.from(document.querySelectorAll<HTMLElement>('mat-form-field.form-field'));
      const alias = fields.find((field) => field.textContent?.includes('Alias público'))!;
      const gender = fields.find((field) => field.textContent?.includes('Género'))!;
      const hint = alias.querySelector('mat-hint')!;
      return {
        gap: gender.getBoundingClientRect().top - hint.getBoundingClientRect().bottom,
        hintText: hint.textContent?.trim(),
      };
    });
    expect(hintLayout.hintText).toContain('cada perfil tiene su propio alias');
    expect(hintLayout.gap).toBeGreaterThanOrEqual(0);

    await page.getByRole('tab', { name: 'Contacto' }).click();
    await expect(page.getByRole('tab', { name: 'Contacto' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    await expect(page.locator('.phone-prefix')).toHaveText('+57');
    const phoneInput = page.getByLabel('Teléfono');
    await phoneInput.fill('300-123-4567');
    await expect(phoneInput).toHaveValue('3001234567');

    await page.getByRole('tab', { name: 'Fotos' }).click();
    await expect(page.locator('.photo-item')).toHaveCount(2);
    await expect(page.locator('.cover-tag')).toHaveText('Portada');
    await expect(page.locator('.photo-status').first()).toHaveText('En revisión');

    const badges = await page.evaluate(() => {
      const figure = document.querySelector('.photo-item')!;
      const cover = figure.querySelector('.cover-tag')!.getBoundingClientRect();
      const status = figure.querySelector('.photo-status')!.getBoundingClientRect();
      const overlap =
        !(cover.right <= status.left || cover.left >= status.right || cover.bottom <= status.top || cover.top >= status.bottom);
      return {
        overlap,
        coverInMedia: !!figure.querySelector('.photo-media .cover-tag'),
        statusInMeta: !!figure.querySelector('.photo-meta .photo-status'),
      };
    });
    expect(badges.overlap).toBe(false);
    expect(badges.coverInMedia).toBe(true);
    expect(badges.statusInMeta).toBe(true);
  });

  test('editar cada perfil desde Mis perfiles abre el perfil seleccionado', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await seedSession(page, agencyUser);
    await mockPanelProfileRoutes(page, [profileDto, secondProfileDto]);
    await page.route(`${API}/auth/current-user`, (route) => json(route, agencyUser));

    await page.goto('/panel/profiles');
    await expect(page.getByRole('heading', { name: 'Mis perfiles' })).toBeVisible();

    const esperanzaRow = page.locator('tr').filter({ hasText: 'Esperanza' });
    await esperanzaRow.getByRole('link', { name: 'Editar perfil' }).click();
    await expect(page).toHaveURL(/\/panel\/profiles\/2$/);
    await expect(page.getByLabel('Alias público del perfil')).toHaveValue('Esperanza');
    await expect(page.getByLabel('Nacionalidad')).toContainText('Argentina');

    await page.goto('/panel/profiles/2');
    await expect(page.getByLabel('Alias público del perfil')).toHaveValue('Esperanza');

    await page.goto('/panel/profiles');
    const carmencitaRow = page.locator('tr').filter({ hasText: 'Carmencita' });
    await carmencitaRow.getByRole('link', { name: 'Editar perfil' }).click();
    await expect(page).toHaveURL(/\/panel\/profiles\/1$/);
    await expect(page.getByLabel('Alias público del perfil')).toHaveValue('Carmencita');
  });

  test('muestra el aviso solo para el perfil incompleto seleccionado', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await seedSession(page, agencyUser);
    await mockPanelProfileRoutes(page, [profileDto, secondProfileDto]);
    await page.route(`${API}/auth/current-user`, (route) => json(route, agencyUser));

    await page.goto('/panel/overview');
    await expect(page.getByRole('heading', { name: 'Carmencita' })).toBeVisible();
    await expect(page.locator('.account-notice')).toHaveCount(0);

    await page.goto('/panel/profiles/2');
    const notice = page.locator('.account-notice');
    await expect(notice).toBeVisible();
    await expect(notice).toContainText('El perfil Esperanza está incompleto.');
    const action = notice.getByRole('link', { name: 'Completar perfil' });
    await expect(action).toHaveAttribute('href', '/panel/profiles/2');

    await page.goto('/panel/profiles/1');
    await expect(page.locator('.account-notice')).toHaveCount(0);
  });

  test('guarda la nacionalidad del perfil sin mover el país de residencia', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await seedSession(page, memberUser);
    await mockPanelProfileRoutes(page);
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    let savedBody: Record<string, unknown> | null = null;
    await page.route(`${API}/profiles/1`, async (route) => {
      const request = route.request();
      if (request.method() === 'PATCH') {
        savedBody = request.postDataJSON() as Record<string, unknown>;
        await json(route, { ...profileDto, ...savedBody });
        return;
      }
      await route.fallback();
    });

    await page.goto('/panel/profiles/1');
    await expect(page.getByLabel('Alias público del perfil')).toHaveValue('Carmencita', {
      timeout: 15000,
    });

    await page.getByLabel('Nacionalidad').click();
    await page.getByRole('option', { name: 'Argentina', exact: true }).click();
    await page.getByRole('tab', { name: 'Contacto' }).click();
    await page
      .getByLabel('Instrucciones de contacto (opcional)')
      .fill('Llamadas solo después de 6 p. m.');
    await page.getByRole('button', { name: /Guardar cambios/ }).click();

    await expect.poll(() => savedBody?.nationality).toBe('Argentina');
    expect(savedBody?.country).toBe('Colombia');
    expect(savedBody?.phoneNumber).toBe('3001234567');
    expect(savedBody?.contactInstructions).toBe('Llamadas solo después de 6 p. m.');
  });
});
