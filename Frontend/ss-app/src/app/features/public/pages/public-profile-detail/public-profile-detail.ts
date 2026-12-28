import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
  viewChild,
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

type SealSheet = 'identity' | 'age' | 'photos';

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
  readonly galleryIndex = signal(0);
  readonly galleryCount = computed(() => this.gridPhotos().length);
  private readonly galleryTrack = viewChild<ElementRef<HTMLElement>>('galleryTrack');
  readonly openingContact = signal(false);
  readonly sealSheet = signal<SealSheet | null>(null);
  readonly reportOpen = signal(false);
  readonly reportReason = signal<string | null>(null);
  readonly reportDetail = signal('');
  readonly reportSending = signal(false);
  readonly reportReasons: ReadonlyArray<{ id: string; es: string; en: string }> = [
    { id: 'minor', es: 'Menor de edad', en: 'Underage' },
    { id: 'photos', es: 'Las fotos no corresponden', en: 'Photos do not match' },
    { id: 'scam', es: 'Parece una estafa', en: 'Looks like a scam' },
    { id: 'other', es: 'Otro', en: 'Other' },
  ];
  private contactResetHandle: number | null = null;

  readonly verificationSeal = computed<{ key: 'identity' | 'age'; date: string | null } | null>(() => {
    const profile = this.profile();
    if (!profile) {
      return null;
    }
    if (profile.verificationLevel === 'IDENTITY_VERIFIED') {
      return { key: 'identity', date: profile.identityVerifiedAt ?? null };
    }
    if (profile.verificationLevel === 'AGE_VERIFIED') {
      return { key: 'age', date: profile.ageVerifiedAt ?? null };
    }
    return null;
  });
  readonly hasPhysicalDetails = computed(() => {
    const profile = this.profile();
    return (
      !!profile &&
      !!(profile.heightCm || profile.weightKg || profile.hairColor || profile.orientation)
    );
  });
  readonly hasTags = computed(() => {
    const profile = this.profile();
    return (
      !!profile && ((profile.services?.length ?? 0) > 0 || (profile.modalities?.length ?? 0) > 0)
    );
  });
  readonly supportWhatsappUrl = computed(() => {
    const digits = this.siteConfig.value('support_whatsapp', '').replace(/\D/g, '');
    return digits ? `https://wa.me/${digits}` : '';
  });
  readonly canSendReport = computed(() => {
    const reason = this.reportReason();
    if (!reason) {
      return false;
    }
    return reason === 'other' ? this.reportDetail().trim().length >= 5 : true;
  });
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
    if (event.key === 'Escape') {
      if (this.reportOpen()) {
        this.closeReport();
        return;
      }
      if (this.sealSheet() !== null) {
        this.closeSeal();
        return;
      }
    }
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
        document.documentElement.lang = 'es';
      }
      if (this.contactResetHandle !== null) {
        clearTimeout(this.contactResetHandle);
        this.contactResetHandle = null;
      }
    });
  }

  ngOnInit(): void {
    if (typeof document !== 'undefined') {
      document.documentElement.lang = this.language();
    }
    if (this.preview) {
      const id = this.route.snapshot.paramMap.get('id');
      if (id) {
        this.loadPreview(id);
      } else {
        this.error.set('not_found');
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
          this.error.set('not_found');
        }
      });
  }

  openCoverLightbox(): void {
    if ((this.profile()?.photos.length ?? 0) > 0) {
      this.openLightbox(this.coverPhotoIndex());
    }
  }

  openGalleryFromStart(): void {
    if ((this.profile()?.photos.length ?? 0) > 0) {
      this.openLightbox(0);
    }
  }

  onGalleryScroll(event: Event): void {
    const track = event.target as HTMLElement | null;
    if (!track) {
      return;
    }
    const step = this.galleryStep(track);
    if (step <= 0) {
      return;
    }
    const index = Math.round(track.scrollLeft / step);
    const max = Math.max(this.galleryCount() - 1, 0);
    this.galleryIndex.set(Math.min(Math.max(index, 0), max));
  }

  scrollGallery(direction: -1 | 1): void {
    const track = this.galleryTrack()?.nativeElement;
    if (!track) {
      return;
    }
    const maxScroll = track.scrollWidth - track.clientWidth;
    if (maxScroll <= 1) {
      const next = Math.min(Math.max(this.galleryIndex() + direction, 0), Math.max(this.galleryCount() - 1, 0));
      this.galleryIndex.set(next);
      return;
    }
    const step = this.galleryStep(track);
    if (step <= 0) {
      return;
    }
    const reduceMotion =
      typeof window !== 'undefined' &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    track.scrollBy({ left: direction * step, behavior: reduceMotion ? 'auto' : 'smooth' });
  }

  private galleryStep(track: HTMLElement): number {
    const first = track.querySelector<HTMLElement>('.gallery-tile');
    if (!first) {
      return 0;
    }
    const gap = Number.parseFloat(getComputedStyle(track).columnGap || '0') || 0;
    return first.offsetWidth + gap;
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
    if (typeof document !== 'undefined') {
      document.documentElement.lang = this.language() === 'en' ? 'en' : 'es';
    }
  }

  onContactClick(): void {
    this.openingContact.set(true);
    if (this.contactResetHandle !== null) {
      clearTimeout(this.contactResetHandle);
    }
    this.contactResetHandle = setTimeout(() => {
      this.openingContact.set(false);
      this.contactResetHandle = null;
    }, 2500) as unknown as number;
  }

  openSeal(sheet: SealSheet): void {
    this.sealSheet.set(sheet);
  }

  closeSeal(): void {
    this.sealSheet.set(null);
  }

  sealTitle(): string {
    switch (this.sealSheet()) {
      case 'identity':
        return this.tr('Identidad verificada', 'Verified identity');
      case 'age':
        return this.tr('Edad verificada', 'Verified age');
      default:
        return this.tr('Fotos verificadas', 'Verified photos');
    }
  }

  sealBody(): string {
    switch (this.sealSheet()) {
      case 'identity':
        return this.tr(
          'Esta persona verificó su identidad con un documento oficial y una selfie ante un proveedor externo de verificación. SweetScort no guarda sus documentos.',
          'This person verified their identity with an official ID document and a selfie through an external verification provider. SweetScort does not store their documents.',
        );
      case 'age':
        return this.tr(
          'Esta persona acreditó ser mayor de 18 años con documento y selfie. Todos los anuncios de SweetScort son de personas mayores de edad.',
          'This person proved they are over 18 with an ID document and a selfie. Every ad on SweetScort belongs to an adult.',
        );
      default:
        return this.tr(
          'Cada foto fue revisada por nuestro equipo antes de publicarse para confirmar que corresponde a la persona del anuncio.',
          'Every photo was reviewed by our team before publishing to confirm it matches the person in the ad.',
        );
    }
  }

  sealDate(): string {
    const profile = this.profile();
    if (!profile) {
      return '';
    }
    const raw =
      this.sealSheet() === 'identity'
        ? profile.identityVerifiedAt
        : this.sealSheet() === 'age'
          ? profile.ageVerifiedAt
          : this.sealSheet() === 'photos'
            ? profile.photosVerifiedAt
            : null;
    return raw ? this.formatDate(raw) : '';
  }

  openReport(): void {
    this.reportReason.set(null);
    this.reportDetail.set('');
    this.reportSending.set(false);
    this.reportOpen.set(true);
  }

  closeReport(): void {
    if (this.reportSending()) {
      return;
    }
    this.reportOpen.set(false);
  }

  selectReportReason(id: string): void {
    this.reportReason.set(id);
  }

  onReportDetail(event: Event): void {
    this.reportDetail.set((event.target as HTMLTextAreaElement).value);
  }

  sendReport(): void {
    const profile = this.profile();
    const reasonId = this.reportReason();
    if (!profile || !reasonId || !this.canSendReport() || this.reportSending()) {
      return;
    }
    const detail = this.reportDetail().trim();
    const reason = this.reportLabel(reasonId);
    const targetId = profile.adId ?? profile.id;
    this.reportSending.set(true);
    this.api.report(targetId, reason, detail || undefined).subscribe({
      next: () => {
        this.reportSending.set(false);
        this.reportOpen.set(false);
        this.notification.success(this.tr('Reporte enviado. Gracias.', 'Report sent. Thank you.'));
      },
      error: (error: unknown) => {
        this.reportSending.set(false);
        let message = this.tr('No se pudo enviar el reporte.', 'Could not send the report.');
        if (error instanceof HttpErrorResponse) {
          const body = error.error;
          if (body && typeof body === 'object' && 'error' in body) {
            const serverMessage = (body as { error?: unknown }).error;
            if (typeof serverMessage === 'string' && serverMessage.trim()) {
              message = serverMessage.trim();
            }
          }
        }
        this.notification.error(message);
      },
    });
  }

  private reportLabel(id: string): string {
    const reason = this.reportReasons.find((item) => item.id === id);
    if (!reason) {
      return id;
    }
    return this.language() === 'en' ? reason.en : reason.es;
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
        .then(() => this.notification.success(this.tr('Enlace copiado.', 'Link copied.')))
        .catch(() =>
          this.notification.error(this.tr('No se pudo copiar el enlace.', 'Could not copy the link.')),
        );
    }
  }

  block(): void {
    const profile = this.profile();
    if (!profile) {
      return;
    }
    if (!this.auth.isLoggedIn()) {
      this.notification.error(
        this.tr('Inicia sesión para bloquear perfiles.', 'Sign in to block profiles.'),
      );
      return;
    }

    this.api.block(profile.id).subscribe({
      next: () => this.notification.success(this.tr('Perfil bloqueado.', 'Profile blocked.')),
      error: () =>
        this.notification.error(
          this.tr('No se pudo bloquear el perfil.', 'Could not block the profile.'),
        ),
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
        this.error.set('not_found');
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
        this.error.set('not_found');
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
        this.error.set('not_found');
        this.loading.set(false);
      },
    });
  }

  private applyProfile(profile: PublicProfileDetail): void {
    this.lightboxPhotoIndex.set(null);
    this.galleryIndex.set(0);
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
