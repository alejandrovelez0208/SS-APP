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
  photos: [],
};

test.describe('Panel - Notificaciones de moderación', () => {
  test('muestra el banner de baja y lo marca como leído', async ({ page }) => {
    await mockApiFallback(page);
    await seedSession(page, memberUser);
    let readId = '';
    await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
    await page.route(`${API}/subscriptions/me`, (route) =>
      json(route, {
        planCode: 'INDEPENDENT',
        planName: 'Independent',
        status: 'ACTIVE',
        monthlyPriceCop: 0,
        maxProfiles: 1,
        includedBoosts: 0,
        startsAt: '2026-12-15T10:00:00Z',
        endsAt: null,
      }),
    );
    await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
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
    await page.route('**/api/panel/notifications/weekly', (route) =>
      json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
    );
    await page.route('**/api/panel/notifications/*/read', async (route) => {
      const match = route.request().url().match(/notifications\/(\d+)\/read/);
      if (match && route.request().method() === 'POST') {
        readId = match[1];
        await route.fulfill({ status: 204 });
        return;
      }
      await json(route, {});
    });
    await page.route(`${API}/panel/notifications`, (route) =>
      json(route, {
        notifications: [
          {
            id: 9,
            type: 'MODERATION_TAKEDOWN',
            title: 'Tu publicación fue dada de baja',
            message: 'Tu perfil o anuncio fue retirado del directorio público.',
            reason: 'Incumplimiento de las reglas de contenido',
            entityType: 'PROFILE',
            entityId: 1,
            actionUrl: '/panel/anuncios',
            createdAt: '2026-12-28T09:00:00Z',
            readAt: null,
          },
        ],
      }),
    );

    await page.goto('/panel/profiles');

    const banner = page.locator('.moderation-notice');
    await expect(banner).toBeVisible({ timeout: 15000 });
    await expect(banner).toContainText('Tu publicación fue dada de baja');
    await expect(banner).toContainText('Motivo: Incumplimiento de las reglas de contenido');
    await expect(banner.getByRole('link', { name: 'Revisar' })).toHaveAttribute(
      'href',
      '/panel/anuncios',
    );

    await banner.getByRole('button', { name: 'Entendido' }).click();

    await expect(banner).toHaveCount(0);
    expect(readId).toBe('9');
  });
});
