import { CurrencyPipe } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnInit,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Meta, Title } from '@angular/platform-browser';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { PublicHeader } from '@shared/components/public-header/public-header';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import { PublicProfileDetail } from '../../models/public-profile.model';

@Component({
  selector: 'app-public-profile-detail',
  imports: [PublicHeader, CurrencyPipe, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './public-profile-detail.html',
  styleUrls: ['./public-profile-detail.css'],
})
export class PublicProfileDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(PublicProfileApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly auth = inject(AuthSessionService);
  private readonly siteConfig = inject(SiteConfigService);
  private readonly notification = inject(NotificationService);

  private readonly preview = this.route.snapshot.data['preview'] === true;

  readonly profile = signal<PublicProfileDetail | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly lightboxPhotoIndex = signal<number | null>(null);
  readonly language = signal<'es' | 'en'>('es');
  readonly cleanHistoryText = computed(() => {
    const months = this.siteConfig.number('clean_history_months', 0);
    return this.tr(
      `Sin reportes en los últimos ${months} meses`,
      `No reports in the last ${months} months`,
    );
  });
  readonly canBlock = this.auth.isLoggedIn();
  readonly contactUrl = computed(() => {
    const profile = this.profile();
    return profile ? this.api.contactUrl(profile.adId ?? profile.id) : '';
  });
  readonly telegramUrl = computed(() => {
    const profile = this.profile();
    if (!profile || !profile.channels.some((channel) => channel.toLowerCase().includes('telegram'))) {
      return '';
    }
    return this.api.contactUrl(profile.adId ?? profile.id, 'TELEGRAM');
  });
  readonly displayAlias = computed(() => {
    const profile = this.profile();
    return profile ? profile.profileAlias || profile.profileName || '' : '';
  });
  readonly adTitle = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    return profile.adTitle || profile.profileName || '';
  });
  readonly aliasInitial = computed(() => {
    const alias = this.displayAlias().trim();
    return alias ? alias.charAt(0).toUpperCase() : '?';
  });
  readonly coverPhoto = computed(
    () => this.profile()?.photos.find((photo) => photo.isCover) ?? null,
  );
  readonly coverPhotoIndex = computed(() => {
    const photos = this.profile()?.photos ?? [];
    const index = photos.findIndex((photo) => photo.isCover);
    return index >= 0 ? index : 0;
  });
  readonly heroCoverUrl = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    return profile.coverUrl || this.coverPhoto()?.url || profile.photos[0]?.url || '';
  });
  readonly coverVerified = computed(() => this.coverPhoto()?.photosVerified === true);
  readonly gridPhotos = computed(() => {
    const profile = this.profile();
    if (!profile || profile.photos.length === 0) {
      return [];
    }
    const coverIndex = this.coverPhotoIndex();
    const withoutCover = profile.photos
      .map((photo, index) => ({ photo, index }))
      .filter((item) => item.index !== coverIndex);
    return withoutCover.length > 0
      ? withoutCover
      : [{ photo: profile.photos[coverIndex], index: coverIndex }];
  });
  readonly showCountry = computed(() => {
    const profile = this.profile();
    const country = profile?.country?.trim() ?? '';
    if (!country) {
      return false;
    }
    const defaultCountry = this.siteConfig.value('default_country', '').trim().toLowerCase();
    return country.toLowerCase() !== defaultCountry;
  });
  readonly locationText = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    return [profile.city, this.showCountry() ? profile.country : '']
      .filter((part): part is string => !!part?.trim())
      .join(', ');
  });
  readonly adHeading = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    const zone = profile.zoneSlug ? this.zoneLabel(profile.zoneSlug) : profile.city;
    const service = profile.services?.[0];
    return service
      ? `${profile.profileName} — ${service} en ${zone}`
      : `${profile.profileName} en ${zone}`;
  });
  readonly lightboxPhoto = computed(() => {
    const profile = this.profile();
    const index = this.lightboxPhotoIndex();
    if (!profile || index === null) {
      return null;
    }
    return profile.photos[index] ?? null;
  });

  private readonly handleKeydown = (event: KeyboardEvent): void => {
    if (this.lightboxPhotoIndex() === null) {
      return;
    }
    if (event.key === 'Escape') {
      this.closeLightbox();
    } else if (event.key === 'ArrowRight') {
      this.nextLightbox();
    } else if (event.key === 'ArrowLeft') {
      this.prevLightbox();
    }
  };

  constructor() {
    effect(() => {
      const profile = this.profile();
      if (profile) {
        this.updateJsonLd(profile);
      }
    });

    afterNextRender(() => {
      if (typeof window !== 'undefined') {
        window.addEventListener('keydown', this.handleKeydown);
      }
    });

    this.destroyRef.onDestroy(() => {
      if (typeof window !== 'undefined') {
        window.removeEventListener('keydown', this.handleKeydown);
      }
      if (typeof document !== 'undefined') {
        document.getElementById('profile-jsonld')?.remove();
      }
    });
  }

  ngOnInit(): void {
    if (this.preview) {
      const id = this.route.snapshot.paramMap.get('id');
      if (id) {
        this.loadPreview(id);
      } else {
        this.error.set('Perfil no encontrado.');
      }
      return;
    }
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const slug = params.get('profileSlug') ?? params.get('slug');
        const id = params.get('id');
        if (slug) {
          this.loadBySlug(slug);
        } else if (id) {
          this.load(id);
        } else {
          this.error.set('Perfil no encontrado.');
        }
      });
  }

  openCoverLightbox(): void {
    if ((this.profile()?.photos.length ?? 0) > 0) {
      this.openLightbox(this.coverPhotoIndex());
    }
  }

  openLightbox(index: number): void {
    this.recordGalleryOpen();
    this.lightboxPhotoIndex.set(index);
  }

  closeLightbox(): void {
    this.lightboxPhotoIndex.set(null);
  }

  nextLightbox(): void {
    this.moveLightbox(1);
  }

  prevLightbox(): void {
    this.moveLightbox(-1);
  }

  retry(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.load(id);
    }
  }

  toggleLanguage(): void {
    this.language.update((value) => (value === 'es' ? 'en' : 'es'));
  }

  tr(es: string, en: string): string {
    return this.language() === 'en' ? en : es;
  }

  displayHeadline(): string {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    return this.language() === 'en' && profile.headlineEn ? profile.headlineEn : profile.headline;
  }

  displayAbout(): string {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    if (this.language() === 'en') {
      return profile.aboutShortEn || profile.aboutLong || profile.aboutShort || '';
    }
    return profile.aboutLong || profile.aboutShort || '';
  }

  formatDate(value: string | null | undefined): string {
    if (!value) {
      return '';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return new Intl.DateTimeFormat('es-CO', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })
      .format(date)
      .replace('.', '');
  }

  share(): void {
    const profile = this.profile();
    if (!profile || typeof window === 'undefined') {
      return;
    }
    const origin = window.location.origin;
    const url = profile.slug && profile.zoneSlug
      ? `${origin}/${this.citySlug(profile.city)}/${profile.zoneSlug}/${profile.slug}`
      : `${origin}/profiles/${profile.id}`;
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      void navigator
        .share({ title: profile.profileAlias || profile.profileName, url })
        .catch(() => undefined);
      return;
    }
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      void navigator.clipboard
        .writeText(url)
        .then(() => this.notification.success('Enlace copiado.'))
        .catch(() => this.notification.error('No se pudo copiar el enlace.'));
    }
  }

  report(): void {
    const profile = this.profile();
    if (!profile) {
      return;
    }

    const reason = window.prompt('Motivo del reporte de este perfil', 'Contenido inapropiado');
    if (!reason || !reason.trim()) {
      return;
    }

    this.api.report(profile.id, reason.trim()).subscribe({
      next: () => this.notification.success('Reporte enviado. Gracias.'),
      error: () => this.notification.error('No se pudo enviar el reporte.'),
    });
  }

  block(): void {
    const profile = this.profile();
    if (!profile) {
      return;
    }
    if (!this.auth.isLoggedIn()) {
      this.notification.error('Inicia sesión para bloquear perfiles.');
      return;
    }

    this.api.block(profile.id).subscribe({
      next: () => this.notification.success('Perfil bloqueado.'),
      error: () => this.notification.error('No se pudo bloquear el perfil.'),
    });
  }

  citySlug(value: string): string {
    return this.slugify(value);
  }

  zoneLabel(slug: string): string {
    return slug
      .split('-')
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' ');
  }

  private recordGalleryOpen(): void {
    const profile = this.profile();
    if (!profile || this.preview || typeof sessionStorage === 'undefined') {
      return;
    }
    const adId = profile.adId ?? profile.id;
    const key = `profile-gallery-opened:${adId}`;
    if (sessionStorage.getItem(key)) {
      return;
    }
    sessionStorage.setItem(key, '1');
    this.api.recordGalleryOpen(adId).subscribe({ error: () => undefined });
  }

  private moveLightbox(step: number): void {
    const profile = this.profile();
    const index = this.lightboxPhotoIndex();
    if (!profile || index === null || profile.photos.length === 0) {
      return;
    }
    const next = (index + step + profile.photos.length) % profile.photos.length;
    this.lightboxPhotoIndex.set(next);
  }

  private updateJsonLd(profile: PublicProfileDetail): void {
    if (typeof document === 'undefined') {
      return;
    }
    const origin = typeof window !== 'undefined' ? window.location.origin : '';
    const data = {
      '@context': 'https://schema.org',
      '@type': 'Person',
      name: this.displayAlias() || profile.profileName,
      description: profile.aboutShort || profile.headline || undefined,
      image: profile.photos.map((photo) => photo.url),
      url: `${origin}/profiles/${profile.id}`,
      address: profile.city
        ? {
            '@type': 'PostalAddress',
            addressLocality: profile.city,
            addressCountry: profile.country || undefined,
          }
        : undefined,
      offers:
        profile.basicRate != null
          ? {
              '@type': 'Offer',
              price: profile.basicRate,
              priceCurrency: profile.currency,
            }
          : undefined,
    };

    let script = document.getElementById('profile-jsonld') as HTMLScriptElement | null;
    if (!script) {
      script = document.createElement('script');
      script.id = 'profile-jsonld';
      script.type = 'application/ld+json';
      document.head.appendChild(script);
    }
    script.textContent = JSON.stringify(data);
  }

  private loadPreview(id: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.profile.set(null);

    this.api.getPreview(id).subscribe({
      next: (profile) => this.applyProfile(profile),
      error: (error: unknown) => {
        console.error('Error loading preview', error);
        this.error.set('Perfil no encontrado o no disponible.');
        this.loading.set(false);
      },
    });
  }

  private load(id: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.profile.set(null);

    this.api.getById(id).subscribe({
      next: (profile) => this.applyProfile(profile),
      error: (error: unknown) => {
        console.error('Error loading public profile', error);
        this.error.set('Perfil no encontrado o no disponible.');
        this.loading.set(false);
      },
    });
  }

  private loadBySlug(slug: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.lightboxPhotoIndex.set(null);
    this.profile.set(null);

    this.api.getBySlug(slug).subscribe({
      next: (profile) => this.applyProfile(profile),
      error: (error: unknown) => {
        console.error('Error loading public profile', error);
        this.error.set('Perfil no encontrado o no disponible.');
        this.loading.set(false);
      },
    });
  }

  private applyProfile(profile: PublicProfileDetail): void {
    this.lightboxPhotoIndex.set(null);
    this.profile.set(profile);
    const zone = profile.zoneSlug ? this.zoneLabel(profile.zoneSlug) : profile.city;
    const location = [zone, profile.city].filter(Boolean).join(', ');
    const brand = this.siteConfig.value('brand_name', '');
    const alias = profile.profileAlias || profile.profileName;
    this.title.setTitle(
      this.preview
        ? `Vista previa — ${alias}`
        : `${alias} · ${profile.adTitle || profile.headline || ''} en ${location} | ${brand}`,
    );
    const rawDescription =
      profile.aboutShort ||
      profile.aboutLong ||
      profile.headline ||
      `${profile.profileName} en ${location}. Perfil verificado en ${this.siteConfig.value('brand_name', '')}.`;
    this.meta.updateTag({
      name: 'description',
      content: rawDescription.length > 155 ? rawDescription.slice(0, 155).trim() : rawDescription,
    });
    if (this.preview) {
      this.meta.updateTag({ name: 'robots', content: 'noindex,nofollow' });
    }
    this.loading.set(false);
    if (!this.preview) {
      this.recordView(profile.id);
      this.canonicalize(profile);
    }
  }

  private recordView(id: string): void {
    if (typeof sessionStorage === 'undefined') {
      return;
    }
    const key = `profile-viewed:${id}`;
    if (sessionStorage.getItem(key)) {
      return;
    }
    sessionStorage.setItem(key, '1');
    const adId = this.profile()?.adId ?? id;
    this.api.recordView(adId).subscribe({ error: () => undefined });
  }

  private canonicalize(profile: PublicProfileDetail): void {
    if (typeof window === 'undefined' || this.preview) {
      return;
    }
    if (!profile.slug || !profile.zoneSlug || !profile.city) {
      return;
    }
    const routeSlug = this.route.snapshot.paramMap.get('profileSlug');
    if (routeSlug === profile.slug) {
      return;
    }
    void this.router.navigate(
      ['/', this.citySlug(profile.city), profile.zoneSlug, profile.slug],
      { replaceUrl: true },
    );
  }

  private slugify(value: string): string {
    return (value || '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/(^-|-$)/g, '');
  }
}
