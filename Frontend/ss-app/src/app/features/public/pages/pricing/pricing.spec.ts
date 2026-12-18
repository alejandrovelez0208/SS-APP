import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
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
  },
];

describe('Pricing', () => {
  let fixture: ComponentFixture<Pricing>;
  let component: Pricing;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Pricing],
      providers: [
        provideRouter([]),
        { provide: PublicPlanApiService, useValue: { list: () => of(plans) } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Pricing);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  });

  it('muestra los limites de anuncios activos que vienen del plan', () => {
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('3 anuncios activos');
    expect(text).toContain('12 fotos');
    expect(text).toContain('2 boosts/mes incluidos');
    expect(text).toContain('Gratis');
  });

  it('muestra los beneficios y CTA devueltos por el backend', () => {
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('sello de identidad');
    expect(text).toContain('Empezar gratis');
    expect(component.plans()[1].featured).toBe(true);
  });
});
