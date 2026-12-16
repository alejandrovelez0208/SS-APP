import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import {
  PublicPlan,
  PublicPlanApiService,
} from '../../data-access/public-plan-api.service';

@Component({
  selector: 'app-pricing',
  imports: [BrandLogo, CurrencyPipe, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './pricing.html',
  styleUrls: ['./pricing.css'],
})
export class Pricing implements OnInit {
  private readonly api = inject(PublicPlanApiService);

  readonly plans = signal<PublicPlan[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list().subscribe({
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

  featureList(plan: PublicPlan): string[] {
    if (!plan.features) {
      return [];
    }
    return plan.features
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean)
      .filter(
        (item) =>
          !/^\d+\s+anuncios activos$/i.test(item) &&
          !/^\d+\s+fotos$/i.test(item) &&
          !/^\d+\s+boosts\/mes$/i.test(item) &&
          !/^anal[ií]tica$/i.test(item),
      );
  }
}
