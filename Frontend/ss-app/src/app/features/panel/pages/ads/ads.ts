import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { resolveApiUrl } from '@shared/utils/api-url';
import { CompletionCard } from '../../components/completion-card/completion-card';
import { computeAdCompletion } from '../../constants/ad-completion';
import { ProfileStateService } from '../../data-access/profile-state.service';
import {
  AdDto,
  PanelAdApiService,
  PanelAdList,
  WeeklyPreference,
} from '../../data-access/panel-ad-api.service';

export type AdFilter = 'ALL' | 'ACTIVE' | 'PENDING_REVIEW' | 'DRAFT' | 'PAUSED' | 'REJECTED';

interface AdRow {
  ad: AdDto;
  viewsLast30Days: number;
  contactClicksLast30Days: number;
  completion: number;
  nextHint: string | null;
}

interface FilterOption {
  value: AdFilter;
  label: string;
}

const FILTER_OPTIONS: FilterOption[] = [
  { value: 'ALL', label: 'Todos' },
  { value: 'ACTIVE', label: 'Publicados' },
  { value: 'PENDING_REVIEW', label: 'En revisión' },
  { value: 'DRAFT', label: 'Borradores' },
  { value: 'PAUSED', label: 'Pausados' },
  { value: 'REJECTED', label: 'Rechazados' },
];

@Component({
  selector: 'app-panel-ads',
  imports: [CompletionCard, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './ads.html',
  styleUrls: ['../../styles/panel-page.css', '../../styles/panel-material.css', './ads.css'],
})
export class PanelAds implements OnInit {
  private readonly api = inject(PanelAdApiService);
  private readonly state = inject(ProfileStateService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);
  private readonly router = inject(Router);

  readonly list = signal<PanelAdList | null>(null);
  readonly weekly = signal<WeeklyPreference | null>(null);
  readonly loading = signal(false);
  readonly busyId = signal<number | null>(null);
  readonly filter = signal<AdFilter>('ALL');
  readonly limitReached = signal(false);
  readonly filterOptions = FILTER_OPTIONS;
  readonly upgradeQueryParams = computed(() => ({
    audience: this.state.isAgency() ? 'AGENCY' : 'INDEPENDENT',
  }));
  readonly showUpgradeCta = computed(() => {
    const data = this.list();
    return (
      this.limitReached() ||
      (!!data && data.activeLimit > 0 && data.activeCount >= data.activeLimit)
    );
  });

  readonly rows = computed<AdRow[]>(() =>
    (this.list()?.ads ?? [])
      .filter((item) => !!item?.ad)
      .map((item) => {
        const completion = computeAdCompletion(item.ad);
        return {
          ad: item.ad,
          viewsLast30Days: item.viewsLast30Days ?? 0,
          contactClicksLast30Days: item.contactClicksLast30Days ?? 0,
          completion: completion.percent,
          nextHint: completion.nextStep?.hint ?? null,
        };
      }),
  );

  readonly counts = computed<Record<AdFilter, number>>(() => {
    const source = this.rows();
    const counts: Record<AdFilter, number> = {
      ALL: source.length,
      ACTIVE: 0,
      PENDING_REVIEW: 0,
      DRAFT: 0,
      PAUSED: 0,
      REJECTED: 0,
    };
    for (const row of source) {
      const status = row.ad.status;
      if (status && status in counts) {
        counts[status as AdFilter] += 1;
      }
    }
    return counts;
  });

  readonly filteredRows = computed(() => {
    const filter = this.filter();
    const source = this.rows();
    return filter === 'ALL' ? source : source.filter((row) => row.ad.status === filter);
  });

  readonly analyticsEnabled = computed(() => this.list()?.analyticsEnabled === true);

  readonly onboardingCompletion = computed(() => computeAdCompletion(null));

  readonly summaryText = computed(() => {
    const counts = this.counts();
    if (counts.ALL === 0) {
      return 'Aún no tienes anuncios.';
    }
    const parts = [
      `${counts.ALL} anuncio${counts.ALL === 1 ? '' : 's'} en total`,
      `${counts.ACTIVE} publicado${counts.ACTIVE === 1 ? '' : 's'}`,
      `${counts.DRAFT} borrador${counts.DRAFT === 1 ? '' : 'es'}`,
    ];
    if (counts.PENDING_REVIEW > 0) parts.push(`${counts.PENDING_REVIEW} en revisión`);
    if (counts.PAUSED > 0) parts.push(`${counts.PAUSED} pausado${counts.PAUSED === 1 ? '' : 's'}`);
    if (counts.REJECTED > 0) parts.push(`${counts.REJECTED} rechazado${counts.REJECTED === 1 ? '' : 's'}`);
    return parts.join(' · ');
  });

  ngOnInit(): void {
    this.load();
    this.api.weeklyPreference().subscribe({
      next: (preference) => this.weekly.set(preference),
      error: () => this.weekly.set(null),
    });
  }

  load(): void {
    this.loading.set(true);
    this.api.list().subscribe({
      next: (list) => {
        this.list.set(list);
        this.limitReached.set(false);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.notification.error(this.errorMessage(error, 'No se pudieron cargar los anuncios.'));
      },
    });
  }

  coverUrl(ad: AdDto): string {
    return resolveApiUrl(ad.coverUrl);
  }

  statusLabel(status: string): string {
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

  editLabel(status: string): string {
    switch (status) {
      case 'DRAFT':
        return 'Continuar borrador';
      case 'REJECTED':
        return 'Corregir anuncio';
      case 'PENDING_REVIEW':
        return 'Revisar';
      default:
        return 'Editar';
    }
  }

  isPrimaryEdit(status: string): boolean {
    return status === 'DRAFT' || status === 'REJECTED' || status === 'PAUSED';
  }

  setFilter(filter: AdFilter): void {
    this.filter.set(filter);
  }

  publish(ad: AdDto): void {
    this.run(
      ad,
      this.api.publish(String(ad.id)),
      (updated) =>
        updated.status === 'ACTIVE' ? 'Anuncio publicado.' : 'Anuncio enviado a revisión.',
    );
  }

  pause(ad: AdDto): void {
    this.run(ad, this.api.pause(String(ad.id)), 'Anuncio pausado.');
  }

  resume(ad: AdDto): void {
    this.run(ad, this.api.resume(String(ad.id)), 'Anuncio reanudado.');
  }

  duplicate(ad: AdDto): void {
    this.run(ad, this.api.duplicate(String(ad.id)), 'Anuncio duplicado como borrador.');
  }

  remove(ad: AdDto): void {
    const message =
      ad.status === 'ACTIVE'
        ? 'Este anuncio está publicado y dejará de ser visible en el directorio. Esta acción no se puede deshacer.'
        : 'Se eliminará el anuncio definitivamente. Las fotos seguirán en tu perfil. Esta acción no se puede deshacer.';
    this.dialog
      .openConfirmation('¿Eliminar anuncio?', message, 'Eliminar', 'Cancelar', 'danger')
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        const wasLastInFilter = this.filter() !== 'ALL' && this.filteredRows().length <= 1;
        this.busyId.set(ad.id);
        this.api.remove(String(ad.id)).subscribe({
          next: () => {
            this.busyId.set(null);
            this.limitReached.set(false);
            this.notification.success('Anuncio eliminado.');
            if (wasLastInFilter) {
              this.filter.set('ALL');
            }
            void this.state.load();
            this.load();
          },
          error: (error: unknown) => {
            this.busyId.set(null);
            this.notification.error(this.errorMessage(error, 'No se pudo eliminar el anuncio.'));
          },
        });
      });
  }

  toggleWeekly(): void {
    const current = this.weekly();
    if (!current) {
      return;
    }
    this.api.setWeeklyPreference(!current.optIn).subscribe({
      next: (preference) => {
        this.weekly.set(preference);
        this.notification.success(
          preference.optIn ? 'Aviso semanal activado.' : 'Aviso semanal desactivado.',
        );
      },
      error: () => this.notification.error('No se pudo actualizar el aviso semanal.'),
    });
  }

  toggleWeeklyWhatsApp(): void {
    const current = this.weekly();
    if (!current) {
      return;
    }
    this.api.setWeeklyPreference(current.optIn || !current.whatsappOptIn, !current.whatsappOptIn).subscribe({
      next: (preference) => {
        this.weekly.set(preference);
        this.notification.success(
          preference.whatsappOptIn ? 'WhatsApp autorizado.' : 'WhatsApp desactivado.',
        );
      },
      error: () => this.notification.error('No se pudo actualizar la preferencia de WhatsApp.'),
    });
  }

  private run(
    ad: AdDto,
    request$: ReturnType<PanelAdApiService['publish']>,
    message: string | ((updated: AdDto) => string),
  ): void {
    this.busyId.set(ad.id);
    request$.subscribe({
      next: (updated) => {
        this.busyId.set(null);
        this.limitReached.set(false);
        this.notification.success(typeof message === 'function' ? message(updated) : message);
        void this.state.load();
        this.load();
      },
      error: (error: unknown) => {
        this.busyId.set(null);
        const text = this.errorMessage(error, 'No se pudo actualizar el anuncio.');
        if (this.isLimitError(text)) {
          this.limitReached.set(true);
        }
        if (text.toLowerCase().includes('verifica tu edad') || text.toLowerCase().includes('verify your age')) {
          this.notification.error(text);
          void this.router.navigate(['/panel/verification']);
          return;
        }
        this.notification.error(text);
      },
    });
  }

  private isLimitError(message: string): boolean {
    const normalized = message.toLowerCase();
    return normalized.includes('anuncios activos') || normalized.includes('active ads');
  }

  private errorMessage(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error;
      if (typeof body === 'string' && body.trim()) {
        return body;
      }
      if (body && typeof body === 'object' && 'error' in body) {
        return String((body as { error: unknown }).error);
      }
    }
    return fallback;
  }
}
