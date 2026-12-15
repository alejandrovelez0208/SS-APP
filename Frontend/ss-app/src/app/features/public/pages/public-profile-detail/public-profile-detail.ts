import { CurrencyPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Meta, Title } from '@angular/platform-browser';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import { PublicProfileDetail } from '../../models/public-profile.model';

@Component({
  selector: 'app-public-profile-detail',
  imports: [BrandLogo, CurrencyPipe, MatButtonModule, MatIconModule, RouterLink],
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
  private readonly notification = inject(NotificationService);

  readonly profile = signal<PublicProfileDetail | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly canBlock = this.auth.isLoggedIn();
  readonly contactUrl = computed(() => {
    const profile = this.profile();
    return profile ? this.api.contactUrl(profile.id) : '';
  });

  constructor() {
    effect(() => {
      const profile = this.profile();
      if (profile) {
        this.updateJsonLd(profile);
      }
    });

    this.destroyRef.onDestroy(() => {
      document.getElementById('profile-jsonld')?.remove();
    });
  }

  ngOnInit(): void {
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
          this.error.set('Profile not found.');
        }
      });
  }

  retry(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.load(id);
    }
  }

  report(): void {
    const profile = this.profile();
    if (!profile) {
      return;
    }

    const reason = window.prompt('Reason for reporting this profile', 'Inappropriate content');
    if (!reason || !reason.trim()) {
      return;
    }

    this.api.report(profile.id, reason.trim()).subscribe({
      next: () => this.notification.success('Report sent. Thank you.'),
      error: () => this.notification.error('Could not send the report.'),
    });
  }

  block(): void {
    const profile = this.profile();
    if (!profile) {
      return;
    }
    if (!this.auth.isLoggedIn()) {
      this.notification.error('Sign in to block profiles.');
      return;
    }

    this.api.block(profile.id).subscribe({
      next: () => this.notification.success('Profile blocked.'),
      error: () => this.notification.error('Could not block the profile.'),
    });
  }

  citySlug(value: string): string {
    return (value || '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/(^-|-$)/g, '');
  }

  zoneLabel(slug: string): string {
    return slug
      .split('-')
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' ');
  }

  private updateJsonLd(profile: PublicProfileDetail): void {
    const data = {
      '@context': 'https://schema.org',
      '@type': 'Person',
      name: profile.profileName,
      description: profile.aboutShort || profile.headline || undefined,
      image: profile.photos.map((photo) => photo.url),
      url: `${window.location.origin}/profiles/${profile.id}`,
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

  private load(id: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.profile.set(null);

    this.api.getById(id).subscribe({
      next: (profile) => this.applyProfile(profile),
      error: (error: unknown) => {
        console.error('Error loading public profile', error);
        this.error.set('Profile not found or not available.');
        this.loading.set(false);
      },
    });
  }

  private loadBySlug(slug: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.profile.set(null);

    this.api.getBySlug(slug).subscribe({
      next: (profile) => this.applyProfile(profile),
      error: (error: unknown) => {
        console.error('Error loading public profile', error);
        this.error.set('Profile not found or not available.');
        this.loading.set(false);
      },
    });
  }

  private applyProfile(profile: PublicProfileDetail): void {
    this.profile.set(profile);
    this.title.setTitle(`${profile.profileName} | SweetScort`);
    this.meta.updateTag({
      name: 'description',
      content:
        profile.aboutShort ||
        profile.headline ||
        `View ${profile.profileName}'s profile on SweetScort.`,
    });
    this.loading.set(false);
    this.recordView(profile.id);
    this.canonicalize(profile);
  }

  private recordView(id: string): void {
    const key = `profile-viewed:${id}`;
    if (sessionStorage.getItem(key)) {
      return;
    }
    sessionStorage.setItem(key, '1');
    this.api.recordView(id).subscribe({ error: () => undefined });
  }

  private canonicalize(profile: PublicProfileDetail): void {
    if (this.route.snapshot.paramMap.get('profileSlug')) {
      return;
    }
    if (!profile.slug || !profile.zoneSlug || !profile.city) {
      return;
    }
    const citySlug = profile.city
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/(^-|-$)/g, '');
    void this.router.navigate(['/', citySlug, profile.zoneSlug, profile.slug], {
      replaceUrl: true,
    });
  }
}
