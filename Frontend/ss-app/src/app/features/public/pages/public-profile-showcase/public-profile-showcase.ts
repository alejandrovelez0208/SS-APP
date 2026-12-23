import { Location } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Meta, Title } from '@angular/platform-browser';
import { SiteConfigService } from '@core/config/site-config.service';
import { PublicHeader } from '@shared/components/public-header/public-header';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import { PublicProfileShowcase } from '../../models/public-profile.model';

@Component({
  selector: 'app-public-profile-showcase',
  imports: [PublicHeader, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './public-profile-showcase.html',
  styleUrls: [
    '../public-profile-detail/public-profile-detail.css',
    './public-profile-showcase.css',
  ],
})
export class PublicProfileShowcasePage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(PublicProfileApiService);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly siteConfig = inject(SiteConfigService);
  private readonly location = inject(Location);
  private readonly destroyRef = inject(DestroyRef);

  readonly showcase = signal<PublicProfileShowcase | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly lightboxPhotoIndex = signal<number | null>(null);
  readonly language = signal<'es' | 'en'>('es');

  readonly aliasInitial = computed(() => {
    const alias = this.showcase()?.profileAlias.trim() ?? '';
    return alias ? alias.charAt(0).toUpperCase() : '?';
  });
  readonly showCountry = computed(() => {
    const country = this.showcase()?.country?.trim() ?? '';
    if (!country) {
      return false;
    }
    const defaultCountry = this.siteConfig.value('default_country', '').trim().toLowerCase();
    return country.toLowerCase() !== defaultCountry;
  });
  readonly cleanHistoryText = computed(() => {
    const months = this.siteConfig.number('clean_history_months', 0);
    return this.tr(
      `Sin reportes en los últimos ${months} meses`,
      `No reports in the last ${months} months`,
    );
  });
  readonly lightboxPhoto = computed(() => {
    const profile = this.showcase();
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
        document.getElementById('profile-showcase-jsonld')?.remove();
      }
    });
  }

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.error.set('Perfil no encontrado.');
      return;
    }
    this.load(id);
  }

  load(id: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.getProfileShowcase(id).subscribe({
      next: (profile) => {
        this.showcase.set(profile);
        this.loading.set(false);
        this.applySeo(profile);
      },
      error: (error: unknown) => {
        console.error('Error loading public profile showcase', error);
        this.loading.set(false);
        this.error.set('Perfil no encontrado o no disponible.');
      },
    });
  }

  toggleLanguage(): void {
    this.language.update((value) => (value === 'es' ? 'en' : 'es'));
  }

  tr(es: string, en: string): string {
    return this.language() === 'en' ? en : es;
  }

  genderLabel(value: string): string {
    const labels: Record<string, [string, string]> = {
      FEMALE: ['Femenino', 'Female'],
      MALE: ['Masculino', 'Male'],
      NON_BINARY: ['No binario', 'Non-binary'],
      OTHER: ['Otro', 'Other'],
    };
    const label = labels[value];
    return label ? this.tr(label[0], label[1]) : value;
  }

  orientationLabel(value: string): string {
    const labels: Record<string, [string, string]> = {
      HETEROSEXUAL: ['Heterosexual', 'Heterosexual'],
      HOMOSEXUAL: ['Homosexual', 'Homosexual'],
      BISEXUAL: ['Bisexual', 'Bisexual'],
      ASEXUAL: ['Asexual', 'Asexual'],
      PANSEXUAL: ['Pansexual', 'Pansexual'],
      QUEER: ['Queer', 'Queer'],
      QUESTIONING: ['En cuestionamiento', 'Questioning'],
      OTHER: ['Otro', 'Other'],
    };
    const label = labels[value];
    return label ? this.tr(label[0], label[1]) : value;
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

  goBack(): void {
    this.location.back();
  }

  isWhatsapp(channel: string): boolean {
    return channel.toLowerCase().includes('whatsapp');
  }

  isTelegram(channel: string): boolean {
    return channel.toLowerCase().includes('telegram');
  }

  profileContactUrl(channel: 'WHATSAPP' | 'TELEGRAM'): string {
    const profile = this.showcase();
    return profile ? this.api.profileContactUrl(profile.id, channel) : '';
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

  private moveLightbox(step: number): void {
    const profile = this.showcase();
    const index = this.lightboxPhotoIndex();
    if (!profile || index === null || profile.photos.length === 0) {
      return;
    }
    const next = (index + step + profile.photos.length) % profile.photos.length;
    this.lightboxPhotoIndex.set(next);
  }

  private recordGalleryOpen(): void {
    const profile = this.showcase();
    if (!profile || typeof sessionStorage === 'undefined') {
      return;
    }
    const key = `profile-showcase-gallery-opened:${profile.id}`;
    if (sessionStorage.getItem(key)) {
      return;
    }
    sessionStorage.setItem(key, '1');
    this.api.recordProfileGalleryOpen(profile.id).subscribe({ error: () => undefined });
  }

  private applySeo(profile: PublicProfileShowcase): void {
    const brand = this.siteConfig.value('brand_name', 'SweetScort');
    this.title.setTitle(`${profile.profileAlias} | ${brand}`);
    this.meta.updateTag({
      name: 'description',
      content: `${profile.profileAlias}${profile.age ? ', ' + profile.age + ' años' : ''}${profile.country ? ', ' + profile.country : ''}. Perfil verificado en ${brand}.`,
    });
    if (typeof document === 'undefined') {
      return;
    }
    const origin = typeof window !== 'undefined' ? window.location.origin : '';
    const data = {
      '@context': 'https://schema.org',
      '@type': 'Person',
      name: profile.profileAlias,
      image: profile.photos.map((photo) => photo.url),
      url: `${origin}/perfil/${profile.id}`,
    };
    let script = document.getElementById('profile-showcase-jsonld') as HTMLScriptElement | null;
    if (!script) {
      script = document.createElement('script');
      script.id = 'profile-showcase-jsonld';
      script.type = 'application/ld+json';
      document.head.appendChild(script);
    }
    script.textContent = JSON.stringify(data);
  }
}
