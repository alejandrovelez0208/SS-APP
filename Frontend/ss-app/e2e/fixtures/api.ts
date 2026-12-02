import { Page, Route } from '@playwright/test';

const API = 'http://localhost:8080/api';

export const adminUser = {
  token: 'e2e-access-token',
  refreshToken: 'e2e-refresh-token',
  email: 'admin@ss-app.test',
  fullName: 'E2E Admin',
  role: 'ADMIN',
  profileId: null,
  profileComplete: true,
  emailVerified: true,
  accountType: null,
};

export const memberUser = {
  ...adminUser,
  email: 'member@ss-app.test',
  fullName: 'E2E Member',
  role: 'USER',
  profileId: 1,
  accountType: 'INDEPENDENT',
};

export const adminProfileSummary = {
  id: 1,
  profileName: 'E2E Ava',
  headline: 'Verified independent profile',
  accountId: 10,
  accountName: 'E2E Account',
  accountEmail: 'account@ss-app.test',
  accountType: 'INDEPENDENT',
  accountEnabled: true,
  accountStatus: 'ACTIVE',
  gender: 'FEMALE',
  age: 27,
  city: 'Medellín',
  country: 'Colombia',
  status: 'ACTIVE',
  verificationStatus: 'VERIFIED',
  photosCount: 2,
  completion: 100,
  complete: true,
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-02T00:00:00Z',
};

export const adminProfileDetail = {
  ...adminProfileSummary,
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
  photos: [
    {
      id: 1,
      url: '/uploads/e2e-ava.jpg',
      primaryPhoto: true,
      sortOrder: 0,
      visibility: 'PUBLIC',
      moderationStatus: 'APPROVED',
    },
  ],
};

export const publicProfilePage = {
  content: [
    {
      id: 1,
      profileName: 'E2E Ava',
      headline: 'Verified independent profile',
      age: 27,
      city: 'Medellín',
      country: 'Colombia',
      coverUrl: '/uploads/e2e-ava.jpg',
    },
  ],
  totalElements: 1,
  totalPages: 1,
  page: 0,
  size: 12,
};

export async function json(route: Route, body: unknown, status = 200): Promise<void> {
  await route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(body),
  });
}

/**
 * Registra un fallback para cualquier llamada a la API no simulada, de forma
 * que un endpoint olvidado falle de manera explícita y rápida.
 */
export async function mockApiFallback(page: Page): Promise<void> {
  await page.route(`${API}/**`, (route) =>
    json(route, { error: `Unexpected API call: ${route.request().url()}` }, 404),
  );
}

export async function seedSession(page: Page, user: typeof adminUser): Promise<void> {
  await page.addInitScript((session) => {
    localStorage.setItem('ss.accessToken', session.token);
    localStorage.setItem('ss.refreshToken', session.refreshToken);
  }, user);
}
