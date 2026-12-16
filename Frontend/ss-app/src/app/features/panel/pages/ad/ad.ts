import { HttpErrorResponse } from '@angular/common/http';
import { DecimalPipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import * as QRCode from 'qrcode';
import { NotificationService } from '@shared/services/notification/notification.service';
import {
  ProfileApiService,
  ProfileReadiness,
} from '@shared/services/profiles/profile-api.service';
import {
  PanelAdApiService,
  PanelAnalyticsOverview,
  ShareAssets,
  WeeklyPreference,
} from '../../data-access/panel-ad-api.service';
import { ProfileStateService } from '../../data-access/profile-state.service';

@Component({
  selector: 'app-panel-ad',
  imports: [DecimalPipe, MatButtonModule, MatIconModule, MatSelectModule, RouterLink],
  templateUrl: './ad.html',
  styleUrls: ['../../styles/panel-page.css', '../../styles/panel-material.css', './ad.css'],
})
export class PanelAd {
  private readonly state = inject(ProfileStateService);
  private readonly api = inject(PanelAdApiService);
  private readonly profileApi = inject(ProfileApiService);
  private readonly notification = inject(NotificationService);
  private readonly router = inject(Router);

  readonly profile = this.state.selectedProfile;
  readonly profiles = this.state.profiles;
  readonly isAgency = this.state.isAgency;
  readonly readiness = signal<ProfileReadiness | null>(null);
  readonly shareAssets = signal<ShareAssets | null>(null);
  readonly analytics = signal<PanelAnalyticsOverview | null>(null);
  readonly weekly = signal<WeeklyPreference | null>(null);
  readonly qrDataUrl = signal<string | null>(null);
  readonly busy = signal(false);
  readonly storyBusy = signal(false);

  private lastReadinessProfileId: string | null = null;

  constructor() {
    effect(() => {
      const profile = this.profile();
      if (profile && profile.id !== this.lastReadinessProfileId) {
        this.lastReadinessProfileId = profile.id;
        this.loadReadiness(profile.id);
        this.qrDataUrl.set(null);
        this.analytics.set(null);
        this.loadShareAssets(profile.id);
        this.loadAnalytics(profile.id);
      }
    });
    this.loadWeeklyPreference();
  }

  isAvailableNow(): boolean {
    const until = this.profile()?.availableNowUntil;
    return !!until && new Date(until).getTime() > Date.now();
  }

  availableUntilLabel(): string {
    const until = this.profile()?.availableNowUntil;
    if (!until) {
      return '';
    }
    return new Intl.DateTimeFormat('es-CO', {
      hour: '2-digit',
      minute: '2-digit',
      day: '2-digit',
      month: 'short',
    }).format(new Date(until));
  }

  selectProfile(value: string): void {
    this.state.selectProfile(value);
  }

  stepLabel(code: string): string {
    switch (code) {
      case 'EMAIL':
        return 'Correo verificado';
      case 'PROFILE_COMPLETE':
        return 'Perfil completo';
      case 'AGE_VERIFIED':
        return 'Mayoría de edad verificada';
      case 'IDENTITY_VERIFIED':
        return 'Identidad verificada';
      case 'ZONE':
        return 'Zona elegida';
      case 'PHOTO_APPROVED':
        return 'Al menos una foto aprobada';
      case 'ACTIVE':
        return 'Anuncio activo';
      default:
        return code;
    }
  }

  statusLabel(): string {
    switch (this.profile()?.adStatus) {
      case 'ACTIVE':
        return 'Publicado';
      case 'PAUSED':
        return 'Pausado';
      default:
        return 'Borrador';
    }
  }

  statusHint(): string {
    switch (this.profile()?.adStatus) {
      case 'ACTIVE':
        return 'Tu anuncio está visible en el directorio público.';
      case 'PAUSED':
        return 'Tu anuncio está oculto, pero tus datos se conservan. Puedes reanudarlo cuando quieras.';
      default:
        return 'Tu anuncio es un borrador: puedes editarlo y previsualizarlo sin verificación.';
    }
  }

  publish(): void {
    const profile = this.profile();
    if (!profile || this.busy()) {
      return;
    }
    if ((this.readiness()?.blockers ?? []).includes('AGE_VERIFIED')) {
      this.notification.error('Verifica tu edad antes de publicar tu anuncio.');
      void this.router.navigate(['/panel/verification']);
      return;
    }
    this.runAction(this.api.publish(profile.id), 'Anuncio publicado.');
  }

  pause(): void {
    const profile = this.profile();
    if (!profile || this.busy()) {
      return;
    }
    this.runAction(this.api.pause(profile.id), 'Anuncio pausado.');
  }

  resume(): void {
    const profile = this.profile();
    if (!profile || this.busy()) {
      return;
    }
    this.runAction(
      this.api.resume(profile.id),
      'Anuncio reanudado. No necesitas verificar de nuevo.',
    );
  }

  toggleAvailableNow(): void {
    const profile = this.profile();
    if (!profile || this.busy()) {
      return;
    }
    if (profile.adStatus !== 'ACTIVE') {
      this.notification.error('Publica tu anuncio antes de activar “Disponible ahora”.');
      return;
    }
    const active = this.isAvailableNow();
    this.busy.set(true);
    const request$ = active
      ? this.api.deactivateAvailableNow(profile.id)
      : this.api.activateAvailableNow(profile.id);
    request$.subscribe({
      next: () => {
        this.busy.set(false);
        this.notification.success(
          active ? '“Disponible ahora” desactivado.' : '“Disponible ahora” activado por 120 minutos.',
        );
        void this.state.reload();
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.notification.error(this.errorMessage(error, 'No se pudo actualizar la disponibilidad.'));
      },
    });
  }

  copyLink(): void {
    const url = this.shareAssets()?.url;
    if (!url || typeof navigator === 'undefined' || !navigator.clipboard) {
      return;
    }
    void navigator.clipboard
      .writeText(url)
      .then(() => this.notification.success('Enlace copiado.'))
      .catch(() => this.notification.error('No se pudo copiar el enlace.'));
  }

  shareProfile(): void {
    const assets = this.shareAssets();
    if (!assets || typeof navigator === 'undefined') {
      return;
    }
    if (typeof navigator.share === 'function') {
      void navigator
        .share({ title: this.profile()?.adTitle || 'Mi anuncio', url: assets.url })
        .catch(() => undefined);
      return;
    }
    this.copyLink();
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
          preference.optIn
            ? 'Aviso semanal activado.'
            : 'Aviso semanal desactivado.',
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
    this.api
      .setWeeklyPreference(current.optIn || !current.whatsappOptIn, !current.whatsappOptIn)
      .subscribe({
        next: (preference) => {
          this.weekly.set(preference);
          this.notification.success(
            preference.whatsappOptIn
              ? 'Aviso semanal por WhatsApp autorizado.'
              : 'Aviso semanal por WhatsApp desactivado.',
          );
        },
        error: () =>
          this.notification.error('No se pudo actualizar la preferencia de WhatsApp.'),
      });
  }

  copyEmbed(): void {
    const html = this.shareAssets()?.embedHtml;
    if (!html || typeof navigator === 'undefined' || !navigator.clipboard) {
      return;
    }
    void navigator.clipboard
      .writeText(html)
      .then(() => this.notification.success('Código HTML de la insignia copiado.'))
      .catch(() => this.notification.error('No se pudo copiar el código.'));
  }

  async downloadStoryCard(): Promise<void> {
    const profile = this.profile();
    const assets = this.shareAssets();
    if (!profile || !assets || this.storyBusy() || typeof document === 'undefined') {
      return;
    }
    this.storyBusy.set(true);
    try {
      const canvas = document.createElement('canvas');
      canvas.width = 1080;
      canvas.height = 1920;
      const ctx = canvas.getContext('2d');
      if (!ctx) {
        return;
      }
      const gradient = ctx.createLinearGradient(0, 0, 0, 1920);
      gradient.addColorStop(0, '#1c1114');
      gradient.addColorStop(1, '#09090b');
      ctx.fillStyle = gradient;
      ctx.fillRect(0, 0, 1080, 1920);

      const cover = profile.photos.find((photo) => photo.isCover)?.url ?? profile.photos[0]?.url;
      if (cover) {
        try {
          const image = await this.loadImage(cover);
          const targetHeight = 1180;
          const ratio = Math.max(1080 / image.width, targetHeight / image.height);
          const drawWidth = image.width * ratio;
          const drawHeight = image.height * ratio;
          ctx.drawImage(
            image,
            (1080 - drawWidth) / 2,
            (targetHeight - drawHeight) / 2,
            drawWidth,
            drawHeight,
          );
        } catch {
          // Si la imagen no permite canvas (CORS), se usa solo el fondo.
        }
      }

      const overlay = ctx.createLinearGradient(0, 760, 0, 1920);
      overlay.addColorStop(0, 'rgba(0,0,0,0)');
      overlay.addColorStop(1, 'rgba(0,0,0,0.92)');
      ctx.fillStyle = overlay;
      ctx.fillRect(0, 760, 1080, 1160);

      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 58px sans-serif';
      ctx.fillText(
        this.fitText(ctx, profile.adTitle || profile.profileName, 64, 990),
        64,
        1320,
      );
      ctx.fillStyle = '#e0c27f';
      ctx.font = '600 34px sans-serif';
      const zone = profile.zoneSlug ? profile.zoneSlug.replace(/-/g, ' ') : profile.city;
      ctx.fillText(this.fitText(ctx, `${zone} · ${profile.city}`, 36, 940), 64, 1385);
      ctx.fillStyle = '#cfcfcf';
      ctx.font = '26px sans-serif';
      ctx.fillText(this.fitText(ctx, assets.url, 24, 690), 64, 1445);

      const qr = await this.loadImage(
        await QRCode.toDataURL(assets.url, { width: 260, margin: 1 }),
      );
      ctx.fillStyle = '#ffffff';
      ctx.fillRect(780, 1510, 240, 240);
      ctx.drawImage(qr, 790, 1520, 220, 220);

      const link = document.createElement('a');
      link.href = canvas.toDataURL('image/png');
      link.download = `tarjeta-${profile.adSlug || profile.id}.png`;
      link.click();
      this.notification.success('Tarjeta 1080×1920 descargada.');
    } catch {
      this.notification.error('No se pudo generar la tarjeta compartible.');
    } finally {
      this.storyBusy.set(false);
    }
  }

  async downloadQr(): Promise<void> {
    const assets = this.shareAssets();
    if (!assets) {
      return;
    }
    try {
      const dataUrl = await QRCode.toDataURL(assets.url, { width: 720, margin: 2 });
      this.qrDataUrl.set(dataUrl);
      if (typeof document !== 'undefined') {
        const link = document.createElement('a');
        link.href = dataUrl;
        link.download = `qr-${this.profile()?.adSlug || this.profile()?.id || 'anuncio'}.png`;
        link.click();
      }
    } catch {
      this.notification.error('No se pudo generar el código QR.');
    }
  }

  private loadShareAssets(profileId: string): void {
    this.api.shareAssets(profileId).subscribe({
      next: (assets) => this.shareAssets.set(assets),
      error: () => this.shareAssets.set(null),
    });
  }

  private loadAnalytics(profileId: string): void {
    this.api.analytics(profileId).subscribe({
      next: (overview) => this.analytics.set(overview),
      error: () => this.analytics.set(null),
    });
  }

  private loadWeeklyPreference(): void {
    this.api.weeklyPreference().subscribe({
      next: (preference) => this.weekly.set(preference),
      error: () => this.weekly.set(null),
    });
  }

  private loadImage(url: string): Promise<HTMLImageElement> {
    return new Promise((resolve, reject) => {
      const image = new Image();
      image.crossOrigin = 'anonymous';
      image.onload = () => resolve(image);
      image.onerror = () => reject(new Error('image load failed'));
      image.src = url;
    });
  }

  private fitText(ctx: CanvasRenderingContext2D, text: string, size: number, maxWidth: number): string {
    ctx.font = `bold ${size}px sans-serif`;
    if (ctx.measureText(text).width <= maxWidth) {
      return text;
    }
    let value = text;
    while (value.length > 1 && ctx.measureText(`${value}…`).width > maxWidth) {
      value = value.slice(0, -1);
    }
    return `${value}…`;
  }

  private runAction(request$: ReturnType<PanelAdApiService['publish']>, successMessage: string): void {
    this.busy.set(true);
    request$.subscribe({
      next: () => {
        this.busy.set(false);
        this.notification.success(successMessage);
        void this.state.reload();
        const profile = this.profile();
        if (profile) {
          this.loadReadiness(profile.id);
        }
      },
      error: (error: unknown) => {
        this.busy.set(false);
        const message = this.errorMessage(error, 'No se pudo actualizar el anuncio.');
        if (message.toLowerCase().includes('verify your age')) {
          this.notification.error('Verifica tu edad antes de publicar tu anuncio.');
          void this.router.navigate(['/panel/verification']);
          return;
        }
        this.notification.error(message);
      },
    });
  }

  private loadReadiness(profileId: string): void {
    this.profileApi.getReadiness(profileId).subscribe({
      next: (readiness) => this.readiness.set(readiness),
      error: () => this.readiness.set(null),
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
