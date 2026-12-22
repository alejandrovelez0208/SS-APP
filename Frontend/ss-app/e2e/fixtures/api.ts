import { Page, Route } from '@playwright/test';

const API = 'http://localhost:8080/api';

export const adminUser = {
  token: 'e2e-access-token',
  refreshToken: 'e2e-refresh-token',
  email: 'admin@ss-app.test',
  fullName: 'E2E Admin',
  role: 'ADMIN',
  accountId: 1,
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
  accountId: 10,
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
export const defaultSiteConfig = {
  settings: {
    brand_name: 'SweetScort',
    brand_logo_text: 'WEETSCORT',
    brand_logo_url: '/logo.png',
    support_whatsapp: '',
    default_currency: 'COP',
    default_country: 'Colombia',
    default_phone_code: '+57',
    default_schedule_from: '09:00',
    default_schedule_to: '21:00',
    default_min_rate: '50000',
    default_orientation: 'HETEROSEXUAL',
    default_city_hint: 'Medellín',
    directory_eyebrow: 'Verified directory',
    directory_title: 'Discover profiles near you',
    directory_description:
      'Explore independent and agency profiles. Filter by city, service and modality to find exactly what you are looking for.',
    directory_verified_badge: 'Verified only',
    directory_updated_badge: 'Updated daily',
    zone_eyebrow: 'Zona verificada',
    zone_title_template: 'Acompañantes verificadas en {zone}',
    zone_verified_badge: 'Solo verificados',
    zone_notice: 'Estamos incorporando perfiles verificados en esta zona. Vuelve pronto.',
    zone_new_label: 'Nuevo',
    catalog_new_threshold: '5',
    catalog_index_threshold: '5',
    analytics_period_days: '30',
    clean_history_months: '12',
    benchmark_min_profiles: '3',
    guarantee_enabled: 'true',
    guarantee_min_contacts: '10',
    guarantee_period_days: '30',
    guarantee_credits: '3',
    verification_age_pass_min: '23',
    verification_consent_version: 'v1',
    terms_version: '2026-12-04',
    payment_methods: 'Nequi, Bancolombia',
    payment_instructions:
      'Transfiere a Nequi o Bancolombia y adjunta el comprobante. Un administrador lo revisa y abona los créditos a tu saldo.',
    age_gate_leave_url: 'https://www.google.com',
    minimum_age: '18',
    ad_editor_placeholder: 'Ej. Acompañante en El Poblado',
    whatsapp_message_template: 'Hola, vi tu perfil en {brand}, ¿estás disponible?',
  },
  boostOptions: [
    { id: 1, days: 7, credits: 1, label: '7 days', sortOrder: 1, active: true },
    { id: 2, days: 30, credits: 3, label: '30 days', sortOrder: 2, active: true },
  ],
};

const defaultOptions = {
  GENDER: [
    { id: 1, groupCode: 'GENDER', optionValue: 'MALE', label: 'Man', description: null, imageUrl: null, icon: 'male', sortOrder: 1, active: true },
    { id: 2, groupCode: 'GENDER', optionValue: 'FEMALE', label: 'Woman', description: null, imageUrl: null, icon: 'female', sortOrder: 2, active: true },
    { id: 3, groupCode: 'GENDER', optionValue: 'NON_BINARY', label: 'Non-binary', description: null, imageUrl: null, icon: 'transgender', sortOrder: 3, active: true },
    { id: 4, groupCode: 'GENDER', optionValue: 'OTHER', label: 'Other', description: null, imageUrl: null, icon: null, sortOrder: 4, active: true },
  ],
  ORIENTATION: [
    { id: 5, groupCode: 'ORIENTATION', optionValue: 'HETEROSEXUAL', label: 'Heterosexual', description: null, imageUrl: null, icon: null, sortOrder: 1, active: true },
    { id: 6, groupCode: 'ORIENTATION', optionValue: 'BISEXUAL', label: 'Bisexual', description: null, imageUrl: null, icon: null, sortOrder: 2, active: true },
  ],
  HAIR_COLOR: [
    { id: 7, groupCode: 'HAIR_COLOR', optionValue: 'Black', label: 'Black', description: null, imageUrl: null, icon: null, sortOrder: 1, active: true },
    { id: 8, groupCode: 'HAIR_COLOR', optionValue: 'Brown', label: 'Brown', description: null, imageUrl: null, icon: null, sortOrder: 2, active: true },
  ],
  DOCUMENT_TYPE: [
    { id: 9, groupCode: 'DOCUMENT_TYPE', optionValue: 'CEDULA_CIUDADANIA', label: 'Cédula de ciudadanía', description: null, imageUrl: null, icon: null, sortOrder: 1, active: true },
    { id: 10, groupCode: 'DOCUMENT_TYPE', optionValue: 'CEDULA_EXTRANJERIA', label: 'Cédula de extranjería', description: null, imageUrl: null, icon: null, sortOrder: 2, active: true },
    { id: 11, groupCode: 'DOCUMENT_TYPE', optionValue: 'PASAPORTE', label: 'Pasaporte', description: null, imageUrl: null, icon: null, sortOrder: 3, active: true },
  ],
  MEMBER_PREFERENCE: [
    { id: 12, groupCode: 'MEMBER_PREFERENCE', optionValue: 'MAN', label: 'Man', description: null, imageUrl: null, icon: null, sortOrder: 1, active: true },
    { id: 13, groupCode: 'MEMBER_PREFERENCE', optionValue: 'WOMAN', label: 'Woman', description: null, imageUrl: null, icon: null, sortOrder: 2, active: true },
    { id: 14, groupCode: 'MEMBER_PREFERENCE', optionValue: 'EVERYONE', label: 'Everyone', description: null, imageUrl: null, icon: null, sortOrder: 3, active: true },
  ],
  PROFILE_TYPE: [
    { id: 15, groupCode: 'PROFILE_TYPE', optionValue: 'independent', label: 'Independent', description: 'I want to publish my own profile.', imageUrl: '/woman.png', icon: 'type-escort', sortOrder: 1, active: true },
    { id: 16, groupCode: 'PROFILE_TYPE', optionValue: 'agency', label: 'Studio', description: 'I manage several profiles.', imageUrl: '/woman.png', icon: 'type-member', sortOrder: 2, active: true },
  ],
};

export const defaultAdTemplates = [
  {
    id: 1,
    title: 'Atención personalizada',
    summary: 'Atención personalizada y discreción en un ambiente cómodo.',
    description:
      'Comparto momentos con personas que buscan una experiencia agradable y sin prisas. Escríbeme para coordinar horario, lugar y detalles.',
    sortOrder: 1,
    active: true,
  },
  {
    id: 2,
    title: 'Cenas y eventos',
    summary: 'Acompañamiento para cenas, eventos y planes especiales.',
    description:
      'Te acompaño a cenas, eventos o planes fuera de casa con buena conversación y presencia. Cuéntame qué necesitas y lo organizamos.',
    sortOrder: 2,
    active: true,
  },
  {
    id: 3,
    title: 'Visitas con cita previa',
    summary: 'Disponible para visitas y encuentros con cita previa.',
    description:
      'Atiendo con cita previa en mi zona. Revisa mis servicios y modalidades, y escríbeme para confirmar disponibilidad y tarifa.',
    sortOrder: 3,
    active: true,
  },
];

export async function mockApiFallback(page: Page): Promise<void> {
  await page.route(`${API}/**`, (route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path === '/api/public/site-config') {
      return json(route, defaultSiteConfig);
    }
    if (path === '/api/public/options') {
      return json(route, defaultOptions);
    }
    if (path.startsWith('/api/public/legal/')) {
      const slug = decodeURIComponent(path.split('/').pop() ?? 'terms');
      return json(route, {
        slug,
        title: slug === 'terms' ? 'Terms of Service' : slug === 'privacy' ? 'Privacy Policy' : '¿Cómo verificamos?',
        body: 'Contenido legal de prueba.',
        version: '2026-12-04',
        active: true,
        updatedAt: '2026-12-04T00:00:00Z',
      });
    }
    if (path === '/api/panel/ad-templates') {
      return json(route, defaultAdTemplates);
    }
    if (path === '/api/public/reference/nationalities') {
      return json(route, { data: { objects: [] } });
    }
    if (path === '/api/public/reference/phone-codes') {
      return json(route, { name: 'Colombia', calling_code: '+57' });
    }
    return json(route, { error: `Unexpected API call: ${route.request().url()}` }, 404);
  });
}

export async function seedSession(page: Page, user: typeof adminUser): Promise<void> {
  await page.addInitScript((session) => {
    localStorage.setItem('ss.accessToken', session.token);
    localStorage.setItem('ss.refreshToken', session.refreshToken);
  }, user);
}
