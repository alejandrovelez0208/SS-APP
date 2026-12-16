import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { NotificationService } from '@shared/services/notification/notification.service';
import { resolveApiUrl } from '@shared/utils/api-url';
import { CompletionCard } from '../../components/completion-card/completion-card';
import { computeAdCompletion } from '../../constants/ad-completion';
import {
  AdDto,
  PanelAdApiService,
  PanelAdList,
  WeeklyPreference,
} from '../../data-access/panel-ad-api.service';

@Component({
  selector: 'app-panel-ads',
  imports: [CompletionCard, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './ads.html',
  styleUrls: ['../../styles/panel-page.css', '../../styles/panel-material.css', './ads.css'],
})
export class PanelAds implements OnInit {
  private readonly api = inject(PanelAdApiService);
  private readonly notification = inject(NotificationService);
  private readonly router = inject(Router);

  readonly list = signal<PanelAdList | null>(null);
  readonly weekly = signal<WeeklyPreference | null>(null);
  readonly loading = signal(false);
  readonly busyId = signal<number | null>(null);

  readonly guideAd = computed<AdDto | null>(() => this.list()?.ads[0]?.ad ?? null);
  readonly guideCompletion = computed(() => computeAdCompletion(this.guideAd()));
  readonly guideTitle = computed(() => {
    const ad = this.guideAd();
    const complete = this.guideCompletion().percent === 100;
    if (!ad) {
      return 'Tu perfil está listo, pero aún no es visible';
    }
    switch (ad.status) {
      case 'ACTIVE':
        return complete ? 'Tu anuncio está publicado y completo' : 'Tu anuncio está publicado';
      case 'PENDING_REVIEW':
        return 'Tu anuncio está en revisión';
      case 'PAUSED':
        return 'Tu anuncio está pausado';
      case 'REJECTED':
        return 'Tu anuncio necesita correcciones';
      default:
        return 'Tu anuncio aún no está publicado';
    }
  });
  readonly guideText = computed(() => {
    const ad = this.guideAd();
    if (!ad) {
      return 'Tu cuenta no publica nada automáticamente. Crea tu primer anuncio, completa sus datos y publícalo para aparecer en el directorio.';
    }
    switch (ad.status) {
      case 'ACTIVE':
        return this.guideCompletion().percent === 100
          ? 'Los clientes ya pueden encontrarte en el directorio.'
          : 'Ya eres visible. Completa los datos pendientes para mostrar tu anuncio mejor.';
      case 'PENDING_REVIEW':
        return 'Lo revisaremos antes de mostrarlo. Revisa que tenga todos los datos para verse mejor.';
      case 'PAUSED':
        return 'No es visible públicamente. Reanúdalo cuando quieras.';
      case 'REJECTED':
        return ad.moderationReason
          ? `Motivo: ${ad.moderationReason}`
          : 'Corrige el anuncio y vuelve a enviarlo para revisión.';
      default:
        return 'Completa los datos pendientes y publícalo para aparecer en el directorio.';
    }
  });
  readonly guideDoneMessage = computed(() =>
    this.guideAd()?.status === 'ACTIVE'
      ? 'Tu anuncio está publicado y completo.'
      : 'Tu anuncio tiene todos los datos. Publícalo para que sea visible.',
  );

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

  publish(ad: AdDto): void {
    this.run(ad, this.api.publish(String(ad.id)), 'Anuncio enviado a revisión.');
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

  toggleWeekly(): void {
    const current = this.weekly();
    if (!current) {
      return;
    }
    this.api.setWeeklyPreference(!current.optIn).subscribe({
      next: (preference) => {
        this.weekly.set(preference);
        this.notification.success(preference.optIn ? 'Aviso semanal activado.' : 'Aviso semanal desactivado.');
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

  private run(ad: AdDto, request$: ReturnType<PanelAdApiService['publish']>, message: string): void {
    this.busyId.set(ad.id);
    request$.subscribe({
      next: () => {
        this.busyId.set(null);
        this.notification.success(message);
        this.load();
      },
      error: (error: unknown) => {
        this.busyId.set(null);
        const text = this.errorMessage(error, 'No se pudo actualizar el anuncio.');
        if (text.toLowerCase().includes('verifica tu edad') || text.toLowerCase().includes('verify your age')) {
          this.notification.error(text);
          void this.router.navigate(['/panel/verification']);
          return;
        }
        this.notification.error(text);
      },
    });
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
