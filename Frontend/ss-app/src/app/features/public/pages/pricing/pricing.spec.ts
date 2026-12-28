import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { PublicPlan, PublicPlanApiService } from '../../data-access/public-plan-api.service';
import { Pricing } from './pricing';

const plans: PublicPlan[] = [
  {
    code: 'FREE',
    name: 'Free',
    priceCop: 0,
    maxProfiles: 3,
    includedBoosts: 0,
    maxPhotos: 3,
    analytics: false,
    features: 'edad verificada, sin análisis ni boosts incluidos',
    benefits: ['edad verificada', 'sin análisis ni boosts incluidos'],
    featured: false,
    ctaLabel: 'Empezar gratis',
    ctaRoute: '/signup',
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
    features: 'sello de identidad',
    benefits: ['sello de identidad'],
    featured: true,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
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
    features: 'panel de agencia',
    benefits: ['panel de agencia'],
    featured: false,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    audience: 'AGENCY',
  },
  {
    code: 'AGENCY_8',
    name: 'Agency 8',
    priceCop: 299000,
    maxProfiles: 12,
    includedBoosts: 12,
    maxPhotos: 12,
    analytics: true,
    features: 'soporte prioritario',
    benefits: ['soporte prioritario'],
    featured: false,
    ctaLabel: 'Elegir plan',
    ctaRoute: '/panel/anuncios',
    audience: 'AGENCY',
  },
];

describe('Pricing', () => {
  let fixture: ComponentFixture<Pricing>;
  let component: Pricing;
  let currentUser: { accountType: string } | null = null;

  async function createComponent(user: { accountType: string } | null = null): Promise<void> {
    currentUser = user;
    await TestBed.configureTestingModule({
      imports: [Pricing],
      providers: [
        provideRouter([]),
        { provide: PublicPlanApiService, useValue: { list: () => of(plans) } },
        { provide: AuthSessionService, useValue: { getCurrentUser: () => currentUser } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Pricing);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('muestra los limites de anuncios activos que vienen del plan', async () => {
    await createComponent();
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('3 anuncios activos');
    expect(text).toContain('12 fotos');
    expect(text).toContain('2 boosts/mes incluidos');
    expect(text).toContain('Gratis');
  });

  it('muestra los beneficios y CTA devueltos por el backend', async () => {
    await createComponent();
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('sello de identidad');
    expect(text).toContain('Empezar gratis');
    expect(component.plans()[1].featured).toBe(true);
  });

  it('separa independientes de agencias en la vitrina pública', async () => {
    await createComponent();
    const cards = () => Array.from(
      fixture.nativeElement.querySelectorAll('.plan-card') as NodeListOf<HTMLElement>,
    ).map((card) => card.querySelector('h2')?.textContent?.trim());

    expect(cards()).toEqual(['Free', 'Pro']);
    expect(fixture.nativeElement.textContent).toContain('Planes para independientes');

    component.setAudience('AGENCY');
    fixture.detectChanges();

    expect(cards()).toEqual(['Agency 3', 'Agency 8']);
    expect(fixture.nativeElement.textContent).toContain('Planes para agencias');
  });

  it('fija el tipo de plan según la cuenta autenticada', async () => {
    await createComponent({ accountType: 'AGENCY' });
    const headers = Array.from(
      fixture.nativeElement.querySelectorAll('.plan-card h2') as NodeListOf<HTMLElement>,
    ).map((element) => element.textContent?.trim());

    expect(headers).toEqual(['Agency 3', 'Agency 8']);
    expect(fixture.nativeElement.querySelector('.audience-switch')).toBeNull();
  });

  it('un independiente autenticado no ve los planes de agencia', async () => {
    await createComponent({ accountType: 'INDEPENDENT' });
    const headers = Array.from(
      fixture.nativeElement.querySelectorAll('.plan-card h2') as NodeListOf<HTMLElement>,
    ).map((element) => element.textContent?.trim());

    expect(headers).toEqual(['Free', 'Pro']);
    expect(fixture.nativeElement.querySelector('.audience-switch')).toBeNull();
  });

  it('un visitante mantiene el CTA original de cada plan', async () => {
    await createComponent();
    const pro = plans[1];

    expect(component.canBuyPlan(pro)).toBe(false);
    expect(component.planRoute(pro)).toBe('/panel/anuncios');
    expect(component.planQueryParams(pro)).toBeNull();
    expect(component.planActionLabel(pro)).toBe('Elegir plan');
  });

  it('un anunciante autenticado va al flujo de compra del plan pago', async () => {
    await createComponent({ accountType: 'INDEPENDENT' });
    const free = plans[0];
    const pro = plans[1];

    expect(component.canBuyPlan(pro)).toBe(true);
    expect(component.planRoute(pro)).toBe('/panel/plan');
    expect(component.planQueryParams(pro)).toEqual({ plan: 'PRO' });
    expect(component.planActionLabel(pro)).toBe('Comprar plan');
    expect(component.canBuyPlan(free)).toBe(false);
    expect(component.planRoute(free)).toBe('/signup');
    expect(component.planActionLabel(free)).toBe('Empezar gratis');
  });

  it('una agencia autenticada envia el codigo de plan de agencia', async () => {
    await createComponent({ accountType: 'AGENCY' });
    const agencyPlan = plans[2];

    expect(component.canBuyPlan(agencyPlan)).toBe(true);
    expect(component.planRoute(agencyPlan)).toBe('/panel/plan');
    expect(component.planQueryParams(agencyPlan)).toEqual({ plan: 'AGENCY_3' });
    expect(component.planActionLabel(agencyPlan)).toBe('Comprar plan');
  });
});
