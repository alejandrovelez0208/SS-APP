import { Buffer } from 'node:buffer';
import type { Page } from '@playwright/test';
import { expect, test } from './fixtures/test';
import { adminUser, json, memberUser, mockApiFallback, seedSession } from './fixtures/api';

const API = 'http://localhost:8080/api';

const plans = [
  {
    code: 'FREE',
    name: 'Free',
    priceCop: 0,
    maxProfiles: 3,
    includedBoosts: 0,
    maxPhotos: 3,
    analytics: false,
    features: 'Edad verificada',
    benefits: ['Edad verificada'],
    featured: false,
    ctaLabel: 'Empezar gratis',
    ctaRoute: '/signup',
    active: true,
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
    features: 'Sello de identidad, garantía de contactos',
    benefits: ['Sello de identidad', 'Garantía de contactos'],
    featured: true,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    active: true,
    audience: 'INDEPENDENT',
  },
  {
    code: 'AGENCY_3',
    name: 'Agency 3',
    priceCop: 149000,
    maxProfiles: 6,
    includedBoosts: 4,
    maxPhotos: 12,
    analytics: true,
    features: 'Panel de agencia',
    benefits: ['Panel de agencia'],
    featured: false,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    active: true,
    audience: 'AGENCY',
  },
];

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

interface OrderFixture {
  id: number;
  credits: number;
  amountCop: number;
  status: string;
  note: string | null;
  orderType: 'PLAN' | 'CREDIT_PACK';
  planCode: string | null;
  periodMonths: number;
  rejectionReason: string | null;
  createdAt: string;
  hasProof: boolean;
}

interface PlanOrderPayload {
  planCode?: string;
  periodMonths?: string;
  note?: string | null;
  file: boolean;
}

interface SubscriptionFixture {
  planCode: string;
  planName: string;
  status: string;
  monthlyPriceCop: number;
  maxProfiles: number;
  includedBoosts: number;
  analytics: boolean;
  startsAt: string;
  endsAt: string | null;
}

interface PanelState {
  activeUser: Record<string, unknown>;
  orders: OrderFixture[];
  subscription: SubscriptionFixture;
  planOrderPayload: PlanOrderPayload | null;
  decision: { id: string; approved: boolean } | null;
}

function toAdminOrder(order: OrderFixture) {
  return {
    ...order,
    accountId: 10,
    accountEmail: memberUser.email,
    method: 'TRANSFER',
    reviewedAt: null,
    reviewedBy: null,
  };
}

function multipartField(raw: string, name: string): string | undefined {
  const match = raw.match(new RegExp(`name="${name}"\\r?\\n\\r?\\n([^\\r\\n]+)`));
  return match?.[1];
}

async function pickPeriod(page: Page, label: string): Promise<void> {
  await page.getByRole('combobox', { name: 'Periodo' }).click();
  await page
    .locator('.mat-mdc-select-panel')
    .getByRole('option', { name: label, exact: true })
    .click();
  await expect(page.locator('.mat-mdc-select-panel')).toHaveCount(0);
}

async function setupPlanRoutes(page: Page): Promise<PanelState> {
  const state: PanelState = {
    activeUser: memberUser as unknown as Record<string, unknown>,
    orders: [],
    subscription: {
      planCode: 'FREE',
      planName: 'Free',
      status: 'TRIAL',
      monthlyPriceCop: 0,
      maxProfiles: 1,
      includedBoosts: 0,
      analytics: false,
      startsAt: '2026-12-15T10:00:00Z',
      endsAt: null,
    },
    planOrderPayload: null,
    decision: null,
  };

  await mockApiFallback(page);
  await seedSession(page, memberUser);
  await page.route(`${API}/auth/current-user`, (route) => json(route, state.activeUser));
  await page.route(`${API}/public/plans**`, (route) => json(route, plans));
  await page.route(`${API}/profiles`, (route) => json(route, [profileDto]));
  await page.route(`${API}/subscriptions/me`, (route) => json(route, state.subscription));
  await page.route(`${API}/panel/notifications`, (route) =>
    json(route, { notifications: [] }),
  );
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
  await page.route(`${API}/credits/orders/me`, (route) => json(route, state.orders));
  await page.route(`${API}/credits/orders/plan`, async (route) => {
    if (route.request().method() !== 'POST') {
      return json(route, {});
    }
    const raw =
      route.request().postDataBuffer()?.toString('utf8') ?? route.request().postData() ?? '';
    const planCode = multipartField(raw, 'planCode');
    const periodMonths = multipartField(raw, 'periodMonths');
    const note = multipartField(raw, 'note') ?? null;
    state.planOrderPayload = {
      planCode,
      periodMonths,
      note,
      file: raw.includes('name="file"'),
    };
    const months = Number(periodMonths ?? '1');
    const plan = plans.find((item) => item.code === planCode);
    const created: OrderFixture = {
      id: 30,
      credits: 0,
      amountCop: (plan?.priceCop ?? 0) * months,
      status: 'PENDING',
      note,
      orderType: 'PLAN',
      planCode: planCode ?? null,
      periodMonths: months,
      rejectionReason: null,
      createdAt: '2026-12-28T12:00:00Z',
      hasProof: true,
    };
    state.orders = [created];
    return json(route, created);
  });
  await page.route('**/api/admin/plans', (route) => json(route, []));
  await page.route('**/api/admin/payment-orders**', async (route) => {
    const url = new URL(route.request().url());
    const match = url.pathname.match(/payment-orders\/(\d+)$/);
    if (route.request().method() === 'PATCH' && match) {
      const body = route.request().postDataJSON() as { approved?: boolean; note?: string };
      state.decision = { id: match[1], approved: !!body.approved };
      const order = state.orders.find((item) => item.id === Number(match[1]));
      if (order) {
        if (body.approved) {
          order.status = 'APPROVED';
          state.subscription = {
            planCode: order.planCode ?? 'PRO',
            planName:
              plans.find((item) => item.code === order.planCode)?.name ?? order.planCode ?? 'Plan',
            status: 'ACTIVE',
            monthlyPriceCop: 69000,
            maxProfiles: 3,
            includedBoosts: 2,
            analytics: true,
            startsAt: '2026-12-28T12:05:00Z',
            endsAt: '2027-03-28T12:05:00Z',
          };
        } else {
          order.status = 'REJECTED';
          order.rejectionReason = body.note ?? null;
        }
        return json(route, toAdminOrder(order));
      }
      return json(route, { error: 'Pedido no encontrado' }, 404);
    }
    const status = url.searchParams.get('status');
    const list =
      status && status !== 'ALL'
        ? state.orders.filter((order) => order.status === status)
        : state.orders;
    return json(route, list.map(toAdminOrder));
  });

  return state;
}

test.describe('Compra de plan desde el panel del anunciante', () => {
  test('flujo completo: /precios -> pedido de plan -> panel -> aprobación admin -> plan activo', async ({
    page,
  }) => {
    const state = await setupPlanRoutes(page);

    await page.goto('/precios');
    await expect(page.getByRole('heading', { name: 'Planes para independientes' })).toBeVisible();
    const proCard = page.locator('.plan-card').filter({ hasText: 'Pro' });
    await expect(proCard.locator('a.plan-action')).toHaveText('Comprar plan');
    await proCard.locator('a.plan-action').click();

    await expect(page).toHaveURL(/\/panel\/plan\?plan=PRO/);
    await expect(page.getByRole('heading', { name: 'Plan y pagos' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('El pago es manual: tu plan se activa')).toBeVisible();
    await expect(page.getByText('Transfiere a Nequi o Bancolombia')).toBeVisible();

    const summary = page.locator('.plan-summary');
    await expect(summary).toContainText('Pro');
    await expect(summary).toContainText('3 anuncios activos');
    await expect(summary).toContainText('12 fotos');
    await expect(summary).toContainText('2 boosts/mes incluidos');
    await expect(summary).toContainText('Sello de identidad');
    await expect(page.locator('.plan-total')).toContainText(/69[.,]000/);

    const submit = page.getByRole('button', { name: 'Enviar comprobante' });
    await expect(submit).toBeDisabled();

    await pickPeriod(page, '3 meses');
    await expect(page.locator('.plan-total')).toContainText(/207[.,]000/);

    await pickPeriod(page, '1 mes');
    await expect(page.locator('.plan-total')).toContainText(/69[.,]000/);

    await page.getByLabel('Comprobante de pago').setInputFiles({
      name: 'comprobante.png',
      mimeType: 'image/png',
      buffer: Buffer.from([0x89, 0x50, 0x4e, 0x47]),
    });
    await expect(page.getByText('comprobante.png')).toBeVisible();
    await page.locator('textarea').fill('Pago de plan Pro');
    await expect(submit).toBeEnabled();

    await submit.click();

    await expect
      .poll(() => state.planOrderPayload)
      .toEqual({
        planCode: 'PRO',
        periodMonths: '1',
        note: 'Pago de plan Pro',
        file: true,
      });
    await expect(
      page.getByText(
        'Pedido de plan creado. Quedará pendiente hasta que la administración verifique el comprobante.',
      ),
    ).toBeVisible();
    await expect(
      page.getByText('Ya tienes un pedido de plan pendiente de revisión.'),
    ).toBeVisible();
    await expect(submit).toBeDisabled();

    const ordersPanel = page.locator('app-panel-orders-list');
    await expect(ordersPanel.getByText('Plan Pro · 1 mes')).toBeVisible();
    await expect(ordersPanel.getByText('Pendiente', { exact: true })).toBeVisible();
    await expect(ordersPanel).toContainText(/69[.,]000/);

    state.activeUser = adminUser as unknown as Record<string, unknown>;
    await page.goto('/admin/payments');
    await expect(page.getByRole('heading', { name: 'Pedidos de pago' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.getByText('Plan PRO · 1 mes(es)')).toBeVisible();

    const row = page.locator('tr').filter({ hasText: memberUser.email });
    await row.getByRole('button', { name: 'Aprobar' }).click();
    await expect.poll(() => state.decision).toEqual({ id: '30', approved: true });
    await expect(page.getByText('Plan activado para la cuenta.')).toBeVisible();

    state.activeUser = memberUser as unknown as Record<string, unknown>;
    await page.goto('/panel/plan');
    await expect(page.getByRole('heading', { name: 'Plan y pagos' })).toBeVisible({
      timeout: 15000,
    });
    await expect(page.locator('.current-plan')).toContainText('Pro');
    await expect(page.locator('.current-plan')).toContainText('Activo');
    const updatedOrders = page.locator('app-panel-orders-list');
    await expect(updatedOrders.getByText('Plan Pro · 1 mes')).toBeVisible();
    await expect(updatedOrders.getByText('Aprobado', { exact: true })).toBeVisible();
  });

  test('bloquea audiencia incorrecta, pedido pendiente y muestra el motivo de rechazo', async ({
    page,
  }) => {
    const state = await setupPlanRoutes(page);

    await page.goto('/panel/plan?plan=AGENCY_3');
    await expect(page.getByRole('heading', { name: 'Plan y pagos' })).toBeVisible({
      timeout: 15000,
    });
    await expect(
      page.getByText('El plan Agency 3 no corresponde a tu tipo de cuenta (independiente).'),
    ).toBeVisible();
    await expect(page.getByRole('button', { name: 'Enviar comprobante' })).toBeDisabled();

    state.orders = [
      {
        id: 31,
        credits: 0,
        amountCop: 69000,
        status: 'PENDING',
        note: null,
        orderType: 'PLAN',
        planCode: 'PRO',
        periodMonths: 1,
        rejectionReason: null,
        createdAt: '2026-12-28T12:00:00Z',
        hasProof: true,
      },
    ];
    await page.goto('/panel/plan?plan=PRO');
    await expect(
      page.getByText('Ya tienes un pedido de plan pendiente de revisión.'),
    ).toBeVisible();
    await expect(page.getByRole('button', { name: 'Enviar comprobante' })).toBeDisabled();

    state.orders = [
      {
        id: 32,
        credits: 0,
        amountCop: 69000,
        status: 'REJECTED',
        note: null,
        orderType: 'PLAN',
        planCode: 'PRO',
        periodMonths: 1,
        rejectionReason: 'Comprobante ilegible',
        createdAt: '2026-12-28T12:00:00Z',
        hasProof: true,
      },
    ];
    await page.goto('/panel/plan?plan=PRO');
    const ordersPanel = page.locator('app-panel-orders-list');
    await expect(ordersPanel.getByText('Rechazado', { exact: true })).toBeVisible();
    await expect(ordersPanel.getByText('Motivo: Comprobante ilegible')).toBeVisible();
  });

  test('valida el comprobante antes de habilitar el envío', async ({ page }) => {
    await setupPlanRoutes(page);

    await page.goto('/panel/plan?plan=PRO');
    await expect(page.getByRole('heading', { name: 'Plan y pagos' })).toBeVisible({
      timeout: 15000,
    });
    const submit = page.getByRole('button', { name: 'Enviar comprobante' });
    await expect(submit).toBeDisabled();

    await page.getByLabel('Comprobante de pago').setInputFiles({
      name: 'nota.txt',
      mimeType: 'text/plain',
      buffer: Buffer.from('no es comprobante'),
    });
    await expect(
      page.getByText('El comprobante debe ser una imagen JPG, PNG, WEBP o un PDF.'),
    ).toBeVisible();
    await expect(submit).toBeDisabled();

    await page.getByLabel('Comprobante de pago').setInputFiles({
      name: 'pago.pdf',
      mimeType: 'application/pdf',
      buffer: Buffer.from('%PDF-1.4'),
    });
    await expect(
      page.getByText('El comprobante debe ser una imagen JPG, PNG, WEBP o un PDF.'),
    ).toHaveCount(0);
    await expect(submit).toBeEnabled();
  });
});
