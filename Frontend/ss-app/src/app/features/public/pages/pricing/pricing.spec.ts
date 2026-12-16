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
    features: '3 anuncios activos, 3 fotos, edad verificada, sin analítica ni boosts incluidos',
  },
  {
    code: 'PRO',
    name: 'Pro',
    priceCop: 69000,
    maxProfiles: 3,
    includedBoosts: 2,
    maxPhotos: 12,
    analytics: true,
    features: '3 anuncios activos, 12 fotos, analítica, 2 boosts/mes, sello de identidad',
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

  it('evita duplicar en la lista los limites ya mostrados', () => {
    expect(component.featureList(plans[0])).toEqual([
      'edad verificada',
      'sin analítica ni boosts incluidos',
    ]);
    expect(component.featureList(plans[1])).toEqual(['sello de identidad']);
  });
});
