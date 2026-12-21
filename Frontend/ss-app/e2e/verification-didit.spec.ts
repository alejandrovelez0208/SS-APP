import { Page } from '@playwright/test';
import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';
const DIDIT_URL = 'https://verification.didit.me/session/e2e';

const pendingRequest = {
  id: 77,
  level: 'ACCOUNT',
  status: 'PENDING',
  provider: 'DIDIT',
  ageVerified: false,
  documentType: null,
  profileId: null,
  profileName: null,
  accountName: 'E2E Member',
  accountEmail: memberUser.email,
  submittedAt: '2026-12-21T10:00:00Z',
  reviewedAt: null,
  reviewedBy: null,
  rejectionReason: null,
  escalated: false,
  appealStatus: null,
  documents: null,
};

interface VerificationMockState {
  sessionCreated: boolean;
  requestStatus: string;
  refreshCount: number;
  refreshDelayMs: number;
}

async function mockVerification(page: Page, state: VerificationMockState): Promise<void> {
  await mockApiFallback(page);
  await seedSession(page, memberUser);
  await page.route(`${API}/auth/current-user`, (route) => json(route, memberUser));
  await page.route(`${API}/profiles`, (route) => json(route, []));
  await page.route(`${API}/subscriptions/me`, (route) =>
    json(route, {
      planCode: 'FREE',
      planName: 'Free',
      status: 'ACTIVE',
      monthlyPriceCop: 0,
      maxProfiles: 3,
      includedBoosts: 0,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    }),
  );
  await page.route(`${API}/panel/notifications/weekly`, (route) =>
    json(route, { optIn: false, whatsappOptIn: false, email: memberUser.email }),
  );
  await page.route(`${API}/verification/me`, (route) => {
    const showRequest = state.sessionCreated;
    return json(route, {
      accountVerified: false,
      profileVerificationAvailable: true,
      pendingCount: showRequest ? 1 : 0,
      supportWhatsapp: '573000000000',
      verifiedProfileIds: [],
      requests: showRequest ? [{ ...pendingRequest, status: state.requestStatus }] : [],
    });
  });
  await page.route(`${API}/verification/didit/session`, (route) => {
    state.sessionCreated = true;
    return json(route, { sessionId: 'session-e2e', url: DIDIT_URL });
  });
  await page.route(`${API}/verification/didit/refresh`, async (route) => {
    state.refreshCount += 1;
    if (state.refreshDelayMs > 0) {
      await new Promise((resolve) => setTimeout(resolve, state.refreshDelayMs));
    }
    return json(route, { ...pendingRequest, status: state.requestStatus });
  });
}

test.describe('Panel - Verificación con Didit', () => {
  test('abre Didit en una pestaña nueva y mantiene la original con acciones', async ({
    page,
    context,
  }) => {
    const state: VerificationMockState = {
      sessionCreated: false,
      requestStatus: 'PENDING',
      refreshCount: 0,
      refreshDelayMs: 0,
    };
    await mockVerification(page, state);
    await context.route('https://verification.didit.me/**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'text/html',
        body: '<!doctype html><html><body><h1>Didit</h1></body></html>',
      }),
    );

    await page.goto('/panel/verification');
    await page.getByRole('button', { name: 'Entendido, continuar' }).click();

    const popupPromise = page.waitForEvent('popup');
    await page.getByRole('button', { name: /Verificar con Didit/ }).click();
    const popup = await popupPromise;
    await expect(popup).toHaveURL(/https:\/\/verification\.didit\.me\/session\/e2e/);

    await expect(page).toHaveURL(/\/panel\/verification$/);
    const notice = page.locator('.didit-notice');
    await expect(notice).toBeVisible();
    await expect(notice.getByText(/Completa la verificación en la nueva pestaña/)).toBeVisible();
    await expect(notice.getByRole('link', { name: 'Volver al panel' })).toBeVisible();
    await expect(notice.getByRole('link', { name: /Abrir verificación en Didit/ })).toHaveCount(0);

    await notice.getByRole('button', { name: /Actualizar estado/ }).click();
    await expect.poll(() => state.refreshCount).toBe(1);
  });

  test('muestra enlace de respaldo cuando el navegador bloquea el popup', async ({ page }) => {
    const state: VerificationMockState = {
      sessionCreated: false,
      requestStatus: 'PENDING',
      refreshCount: 0,
      refreshDelayMs: 0,
    };
    await mockVerification(page, state);
    await page.addInitScript(() => {
      window.open = () => null;
    });

    await page.goto('/panel/verification');
    await page.getByRole('button', { name: 'Entendido, continuar' }).click();
    await page.getByRole('button', { name: /Verificar con Didit/ }).click();

    const notice = page.locator('.didit-notice');
    await expect(notice).toBeVisible();
    const fallback = notice.getByRole('link', { name: /Abrir verificación en Didit/ });
    await expect(fallback).toBeVisible();
    await expect(fallback).toHaveAttribute('href', DIDIT_URL);
    await expect(fallback).toHaveAttribute('target', '_blank');
    await expect(fallback).toHaveAttribute('rel', /noopener/);
    await expect(fallback).toHaveAttribute('rel', /noreferrer/);
    await expect(page).toHaveURL(/\/panel\/verification$/);
  });

  test('al volver con ?didit=return actualiza el estado y limpia la URL', async ({ page }) => {
    const state: VerificationMockState = {
      sessionCreated: true,
      requestStatus: 'PENDING',
      refreshCount: 0,
      refreshDelayMs: 0,
    };
    await mockVerification(page, state);

    await page.goto('/panel/verification?didit=return');

    await expect.poll(() => state.refreshCount).toBe(1);
    await expect(page).not.toHaveURL(/didit=return/);
    await expect(page.locator('.didit-notice')).toBeVisible();
  });

  test('actualiza una sola vez al recuperar foco o visibilidad', async ({ page }) => {
    const state: VerificationMockState = {
      sessionCreated: true,
      requestStatus: 'PENDING',
      refreshCount: 0,
      refreshDelayMs: 80,
    };
    await mockVerification(page, state);

    await page.goto('/panel/verification');
    await expect(page.getByText(/Cuenta pendiente de verificación/)).toBeVisible();

    await page.evaluate(() => {
      window.dispatchEvent(new Event('focus'));
      document.dispatchEvent(new Event('visibilitychange'));
    });

    await expect.poll(() => state.refreshCount).toBe(1);
    await page.waitForTimeout(150);
    expect(state.refreshCount).toBe(1);
  });
});
