import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { ProfileStateService } from '../../data-access/profile-state.service';
import {
  AnalyticsAccountOverview,
  AnalyticsOverview,
  PanelAnalyticsApiService,
} from '../../data-access/analytics-api.service';

const WEEKDAYS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

@Component({
  selector: 'app-panel-analytics',
  imports: [MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './analytics.html',
  styleUrls: ['../../styles/panel-page.css', './analytics.css'],
})
export class PanelAnalytics implements OnInit {
  private readonly api = inject(PanelAnalyticsApiService);
  readonly state = inject(ProfileStateService);

  readonly analyticsEnabled = this.state.analyticsEnabled;
  readonly isAgency = this.state.isAgency;
  readonly profiles = this.state.profiles;

  readonly selectedProfileId = signal<string | null>(null);
  readonly overview = signal<AnalyticsOverview | null>(null);
  readonly account = signal<AnalyticsAccountOverview | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  readonly selectedProfile = computed(() => {
    const id = this.selectedProfileId();
    const list = this.profiles();
    return list.find((profile) => profile.id === id) ?? this.state.selectedProfile() ?? list[0] ?? null;
  });

  readonly maxDailyViews = computed(() => {
    const series = this.overview()?.dailySeries ?? [];
    return Math.max(1, ...series.map((point) => point.views));
  });

  readonly topDays = computed(() =>
    (this.overview()?.weekdayDemand ?? [])
      .map((slot) => ({ ...slot, label: WEEKDAYS[slot.slot] ?? '' }))
      .filter((slot) => slot.views > 0 || slot.contactClicks > 0)
      .sort((a, b) => b.views - a.views || b.contactClicks - a.contactClicks)
      .slice(0, 3),
  );

  readonly topHours = computed(() =>
    (this.overview()?.hourDemand ?? [])
      .map((slot) => ({ ...slot, label: `${String(slot.slot).padStart(2, '0')}:00` }))
      .filter((slot) => slot.views > 0 || slot.contactClicks > 0)
      .sort((a, b) => b.views - a.views || b.contactClicks - a.contactClicks)
      .slice(0, 4),
  );

  readonly recommendations = computed<string[]>(() => {
    const data = this.overview();
    if (!data) {
      return [];
    }
    const tips: string[] = [];
    if (!data.visible) {
      tips.push('Tu anuncio no está visible públicamente: publícalo o reactívalo desde Mis anuncios.');
    }
    if (data.uniqueViewsLast30Days === 0) {
      tips.push('Aún no hay vistas únicas en el periodo. Revisa que tu anuncio esté publicado y completo.');
    } else if (data.contactClicksLast30Days === 0) {
      tips.push('Tienes vistas pero ningún clic de contacto: revisa fotos, título y tarifa.');
    }
    if (data.benchmarkAvailable && data.benchmarkAverageClicks != null) {
      if (data.contactClicksLast30Days < data.benchmarkAverageClicks) {
        tips.push(
          `Tus clics están por debajo del promedio anónimo de tu zona (${data.benchmarkAverageClicks}).`,
        );
      } else if (data.contactClicksLast30Days > data.benchmarkAverageClicks) {
        tips.push('Tus clics están por encima del promedio anónimo de tu zona.');
      }
    }
    if (data.boostImpact.boostedDays === 0) {
      tips.push('No usaste boosts en el periodo. Un boost puede aumentar la exposición de tu anuncio.');
    }
    if (data.zonePosition != null && data.zoneTotal > 0) {
      tips.push(`Estás en la posición ${data.zonePosition} de ${data.zoneTotal} anuncios de tu zona.`);
    }
    return tips;
  });

  async ngOnInit(): Promise<void> {
    if (this.profiles().length === 0) {
      await this.state.load();
    }
    const initial = this.state.selectedProfile() ?? this.profiles()[0] ?? null;
    this.selectedProfileId.set(initial?.id ?? null);
    if (!this.analyticsEnabled()) {
      return;
    }
    this.loadAccount();
    if (initial) {
      this.loadOverview(initial.id);
    }
  }

  selectProfileById(profileId: string | number): void {
    const id = String(profileId);
    this.selectedProfileId.set(id);
    this.state.selectProfile(id);
    this.loadOverview(id);
  }

  chartBarHeight(views: number): number {
    if (views <= 0) {
      return 0;
    }
    return Math.max(4, Math.round((views * 100) / this.maxDailyViews()));
  }

  formatTrend(value: number | null): string {
    if (value === null || value === undefined) {
      return 'Sin periodo anterior comparable';
    }
    const sign = value > 0 ? '+' : '';
    return `${sign}${value}% vs. periodo anterior`;
  }

  benchmarkDifference(data: AnalyticsOverview): number | null {
    if (!data.benchmarkAvailable || data.benchmarkAverageClicks == null) {
      return null;
    }
    return Math.round((data.contactClicksLast30Days - data.benchmarkAverageClicks) * 10) / 10;
  }

  adStatusLabel(status: string | null): string {
    switch (status) {
      case 'ACTIVE':
        return 'Publicado';
      case 'PAUSED':
        return 'Pausado';
      case 'PENDING_REVIEW':
        return 'En revisión';
      case 'REJECTED':
        return 'Rechazado';
      default:
        return 'Borrador';
    }
  }

  private loadAccount(): void {
    if (!this.isAgency()) {
      return;
    }
    this.api.account().subscribe({
      next: (account) => this.account.set(account),
      error: (error: unknown) => console.error('Error loading account analytics', error),
    });
  }

  private loadOverview(profileId: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.overview(profileId).subscribe({
      next: (overview) => {
        this.overview.set(overview);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading analytics', error);
        this.loading.set(false);
        this.error.set(this.errorMessage(error, 'No se pudo cargar la analítica. Intenta de nuevo.'));
      },
    });
  }

  private errorMessage(error: unknown, fallback: string): string {
    const body = (error as { error?: unknown } | null)?.error;
    if (typeof body === 'string' && body.trim()) {
      return body;
    }
    if (body && typeof body === 'object') {
      const record = body as Record<string, unknown>;
      const message = record['message'] ?? record['error'];
      if (typeof message === 'string' && message.trim()) {
        return message;
      }
    }
    return fallback;
  }
}
