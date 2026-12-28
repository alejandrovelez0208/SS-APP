import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink, ActivatedRoute } from '@angular/router';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import {
  PublicPlan,
  PublicPlanApiService,
} from '../../data-access/public-plan-api.service';

type PlanAudience = 'INDEPENDENT' | 'AGENCY';

@Component({
  selector: 'app-pricing',
  imports: [BrandLogo, CurrencyPipe, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './pricing.html',
  styleUrls: ['./pricing.css'],
})
export class Pricing implements OnInit {
  private readonly api = inject(PublicPlanApiService);
  private readonly auth = inject(AuthSessionService);
  private readonly route = inject(ActivatedRoute);

  readonly plans = signal<PublicPlan[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly audience = signal<PlanAudience>('INDEPENDENT');
  readonly audienceLocked = signal(false);
  readonly isAdvertiser = signal(false);

  readonly filteredPlans = computed(() =>
    this.plans().filter((plan) => this.audienceOf(plan) === this.audience()),
  );

  readonly isAgencyAudience = computed(() => this.audience() === 'AGENCY');
  readonly heroTitle = computed(() =>
    this.audience() === 'AGENCY' ? 'Planes para agencias' : 'Planes para independientes',
  );
  readonly heroLead = computed(() =>
    this.audience() === 'AGENCY'
      ? 'Gestiona varios perfiles y anuncios activos desde un solo panel, con analítica y boosts incluidos.'
      : 'Publica tus anuncios, hazte visible en tu zona y haz crecer tu perfil con herramientas pensadas para ti.',
  );
  readonly audienceNote = computed(() =>
    this.isAgencyAudience()
      ? 'Los planes de agencia permiten administrar varios perfiles y anuncios activos.'
      : 'Los planes de independiente están pensados para tu perfil y tus anuncios personales.',
  );

  ngOnInit(): void {
    const requested = this.route.snapshot.queryParamMap.get('audience');
    if (requested === 'AGENCY' || requested === 'INDEPENDENT') {
      this.audience.set(requested);
    }
    const user = this.auth.getCurrentUser();
    if (user?.accountType === 'AGENCY') {
      this.audience.set('AGENCY');
      this.audienceLocked.set(true);
    } else if (user?.accountType === 'INDEPENDENT') {
      this.audience.set('INDEPENDENT');
      this.audienceLocked.set(true);
    }
    this.isAdvertiser.set(
      user?.accountType === 'INDEPENDENT' || user?.accountType === 'AGENCY',
    );
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    const userType = this.auth.getCurrentUser()?.accountType;
    const filter = userType === 'AGENCY' || userType === 'INDEPENDENT' ? userType : undefined;
    this.api.list(filter).subscribe({
      next: (plans) => {
        this.plans.set(plans);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('No pudimos cargar los planes. Intenta de nuevo.');
      },
    });
  }

  setAudience(value: PlanAudience): void {
    if (!this.audienceLocked()) {
      this.audience.set(value);
    }
  }

  audienceOf(plan: PublicPlan): PlanAudience {
    if (plan.audience === 'AGENCY' || plan.audience === 'INDEPENDENT') {
      return plan.audience;
    }
    return plan.code?.toLowerCase().startsWith('agency') ? 'AGENCY' : 'INDEPENDENT';
  }

  isRecommended(plan: PublicPlan): boolean {
    if (plan.featured) {
      return true;
    }
    return this.isAgencyAudience() && plan === this.filteredPlans()[0];
  }

  planIcon(plan: PublicPlan): string {
    switch (plan.code) {
      case 'FREE':
        return 'rocket_launch';
      case 'PRO':
        return 'workspace_premium';
      case 'AGENCY_3':
        return 'groups';
      case 'AGENCY_8':
        return 'domain';
      default:
        return this.isAgencyAudience() ? 'groups' : 'workspace_premium';
    }
  }

  planTag(plan: PublicPlan): string {
    return this.audienceOf(plan) === 'AGENCY' ? 'Agencia' : 'Independiente';
  }

  canBuyPlan(plan: PublicPlan): boolean {
    return this.isAdvertiser() && plan.priceCop > 0;
  }

  planRoute(plan: PublicPlan): string {
    return this.canBuyPlan(plan) ? '/panel/plan' : (plan.ctaRoute || '/profiles');
  }

  planQueryParams(plan: PublicPlan): { plan: string } | null {
    return this.canBuyPlan(plan) ? { plan: plan.code } : null;
  }

  planActionLabel(plan: PublicPlan): string {
    return this.canBuyPlan(plan) ? 'Comprar plan' : (plan.ctaLabel || 'Elegir plan');
  }
}
