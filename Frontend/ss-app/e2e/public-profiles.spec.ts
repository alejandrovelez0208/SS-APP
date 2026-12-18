import { expect, test } from './fixtures/test';
import {
  json,
  mockApiFallback,
  publicProfilePage,
} from './fixtures/api';

test.describe('CatÃ¡logo pÃºblico', () => {
  test('lista los perfiles pÃºblicos y permite abrir el detalle', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));
    await page.route('**/api/public/listings/by-profile/1', (route) =>
      json(route, {
        id: 1,
        profileName: 'E2E Ava',
        headline: 'Verified independent profile',
        aboutShort: 'Short bio',
        aboutLong: 'Long bio for E2E.',
        age: 27,
        city: 'MedellÃ­n',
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
        scheduleFrom: null,
        scheduleTo: null,
        services: ['Dinner'],
        departures: [],
        channels: ['WhatsApp'],
        modalities: ['Own place'],
        photos: [],
      }),
    );

    await page.goto('/profiles');

    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    await expect(page.getByText('E2E Ava')).toBeVisible();

    await page.getByRole('link', { name: /E2E Ava/ }).click();

    await expect(page).toHaveURL(/\/profiles\/1$/);
    await expect(page.getByRole('heading', { name: 'E2E Ava' })).toBeVisible();
    await expect(page.getByText('Long bio for E2E.')).toBeVisible();
  });

  test('una sesión vencida no bloquea el catálogo público', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/auth/current-user', (route) =>
      json(route, { error: 'Unauthorized' }, 401),
    );
    await page.route('**/api/auth/refresh', (route) =>
      json(route, { error: 'Invalid refresh token' }, 400),
    );
    await page.route('**/api/auth/logout', (route) => json(route, { message: 'ok' }));
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.addInitScript(() => {
      localStorage.setItem('ss.accessToken', 'stale-access-token');
      localStorage.setItem('ss.refreshToken', 'stale-refresh-token');
    });

    await page.goto('/profiles');

    await expect(page).toHaveURL(/\/profiles$/);
    await expect(page.getByRole('heading', { name: 'Discover profiles' })).toBeVisible();
    await expect(page.getByText('E2E Ava')).toBeVisible();

    const storedTokens = await page.evaluate(() => ({
      access: localStorage.getItem('ss.accessToken'),
      refresh: localStorage.getItem('ss.refreshToken'),
    }));
    expect(storedTokens).toEqual({ access: null, refresh: null });
  });
});


