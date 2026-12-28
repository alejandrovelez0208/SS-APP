import {
  AfterViewInit,
  Component,
  DestroyRef,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Meta, Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PublicHeader } from '@shared/components/public-header/public-header';
import { SiteConfigService } from '@core/config/site-config.service';
import { AppOptionsService } from '@core/config/app-options.service';
import { CatalogType } from '@shared/models/catalog.model';
import { CatalogApiService } from '@shared/services/catalogs/catalog-api.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { debounceTime, Subject } from 'rxjs';
import { FavoritesService } from '../../data-access/favorites.service';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import { Zone, ZoneApiService } from '@shared/services/zones/zone-api.service';
import {
  CatalogOption,
  PublicProfileGender,
  PublicProfileSummary,
} from '../../models/public-profile.model';

@Component({
  selector: 'app-public-profiles',
  imports: [
    CurrencyPipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    PublicHeader,
    RouterLink,
  ],
  templateUrl: './public-profiles.html',
  styleUrls: ['./public-profiles.css'],
})
export class PublicProfiles implements OnInit, AfterViewInit, OnDestroy {
  private readonly api = inject(PublicProfileApiService);
  readonly siteConfig = inject(SiteConfigService);
  private readonly appOptions = inject(AppOptionsService);
  private readonly catalogApi = inject(CatalogApiService);
  private readonly favoritesService = inject(FavoritesService);
  private readonly notification = inject(NotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly zoneApi = inject(ZoneApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);

  @ViewChild('sentinel')
  set sentinel(element: ElementRef<HTMLDivElement> | undefined) {
    if (element) {
      this.sentinelElement = element;
      this.observer?.observe(element.nativeElement);
    }
  }

  private sentinelElement?: ElementRef<HTMLDivElement>;

  private readonly filtersInput$ = new Subject<void>();
  private observer?: IntersectionObserver;
  private requestId = 0;
  private page = 0;

  readonly pageSize = 12;
  readonly search = signal('');
  // Ciudad oculta temporalmente en la UI (lanzamiento en Medellín); se conserva para reactivarla.
  readonly city = signal('');
  readonly zone = signal('');
  readonly zones = signal<Zone[]>([]);
  readonly zonesReady = signal(false);
  readonly zoneInfo = computed(
    () => this.zones().find((zone) => zone.slug === this.zone()) ?? null,
  );
  readonly soleZone = computed(() => (this.zones().length === 1 ? this.zones()[0] : null));
  readonly displayZone = computed(
    () => this.zoneInfo() ?? (!this.zone() ? this.soleZone() : null),
  );
  readonly queryZone = computed(() => this.zone() || this.soleZone()?.slug || '');
  readonly gender = signal<PublicProfileGender | null>(null);
  readonly serviceId = signal<number | null>(null);
  readonly modalityId = signal<number | null>(null);
  readonly availableNow = signal(false);
  readonly services = signal<CatalogOption[]>([]);
  readonly modalities = signal<CatalogOption[]>([]);
  readonly profiles = signal<PublicProfileSummary[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly loadingMore = signal(false);
  readonly error = signal<string | null>(null);
  readonly hasMore = signal(true);
  readonly failedImages = signal<Set<string>>(new Set());
  readonly favorites = this.favoritesService.favorites;

  readonly genderOptions = computed<Array<{ value: PublicProfileGender | null; label: string }>>(() => [
    { value: null, label: 'Todos los géneros' },
    ...this.appOptions
      .optionsFor('GENDER')
      .map((option) => ({ value: option.optionValue as PublicProfileGender, label: option.label })),
  ]);

  constructor() {
    this.filtersInput$
      .pipe(debounceTime(350), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.resetAndLoad());
  }

  ngOnInit(): void {
    const brand = this.siteConfig.value('brand_name', '');
    const directoryTitle = this.siteConfig.value('directory_title', '');
    this.title.setTitle(directoryTitle ? `${directoryTitle} | ${brand}` : brand);
    this.meta.updateTag({
      name: 'description',
      content: this.siteConfig.value('directory_description', ''),
    });
    this.loadCatalogOptions();
    this.loadZones();

    let first = true;
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const zoneParam = params.get('zone') ?? '';
        if (!first && zoneParam === this.zone()) {
          return;
        }
        first = false;
        this.zone.set(zoneParam);
        if (zoneParam && this.zonesReady() && !this.zones().some((zone) => zone.slug === zoneParam)) {
          void this.router.navigate(['/profiles'], { replaceUrl: true });
          return;
        }
        this.applyZoneMeta();
        this.resetAndLoad();
      });
  }

  ngAfterViewInit(): void {
    if (typeof IntersectionObserver === 'undefined') {
      return;
    }
    this.observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          this.loadNext();
        }
      },
      { rootMargin: '400px 0px' },
    );

    if (this.sentinelElement) {
      this.observer.observe(this.sentinelElement.nativeElement);
    }
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  updateSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
    this.filtersInput$.next();
  }

  updateCity(event: Event): void {
    this.city.set((event.target as HTMLInputElement).value);
    this.filtersInput$.next();
  }

  updateGender(value: PublicProfileGender | null): void {
    this.gender.set(value);
    this.resetAndLoad();
  }

  updateService(value: number | null): void {
    this.serviceId.set(value);
    this.resetAndLoad();
  }

  updateModality(value: number | null): void {
    this.modalityId.set(value);
    this.resetAndLoad();
  }

  toggleAvailableNow(): void {
    this.availableNow.update((value) => !value);
    this.resetAndLoad();
  }

  clearFilters(): void {
    this.search.set('');
    this.city.set('');
    this.gender.set(null);
    this.serviceId.set(null);
    this.modalityId.set(null);
    this.availableNow.set(false);
    this.resetAndLoad();
  }

  retry(): void {
    this.resetAndLoad();
  }

  isActiveZone(slug: string): boolean {
    return this.zone() === slug || (!this.zone() && this.soleZone()?.slug === slug);
  }

  hasZone(): boolean {
    return !!this.zone();
  }

  isFavorite(id: string): boolean {
    return this.favorites().has(id);
  }

  toggleFavorite(event: Event, profile: PublicProfileSummary): void {
    event.preventDefault();
    event.stopPropagation();
    const active = this.favoritesService.toggle(profile.id);
    this.notification.success(active ? 'Agregado a favoritos.' : 'Eliminado de favoritos.');
  }

  imageFor(profile: PublicProfileSummary): string {
    return profile.coverUrl;
  }

  onImageError(profile: PublicProfileSummary): void {
    this.failedImages.update((ids) => new Set(ids).add(profile.id));
  }

  isImageFailed(id: string): boolean {
    return this.failedImages().has(id);
  }

  zoneTitle(name: string): string {
    return this.siteConfig.value('zone_title_template', '').replace('{zone}', name);
  }

  initial(name: string): string {
    return name.charAt(0).toUpperCase();
  }

  zoneLabel(value: string | null | undefined): string {
    return (value || '')
      .split('-')
      .filter(Boolean)
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' ');
  }

  share(event: Event, profile: PublicProfileSummary): void {
    event.preventDefault();
    event.stopPropagation();

    const url = profile.slug && profile.zoneSlug
      ? `${window.location.origin}/${this.citySlug(profile.city)}/${profile.zoneSlug}/${profile.slug}`
      : `${window.location.origin}/profiles/${profile.id}`;
    if (navigator.share) {
      void navigator.share({ title: profile.profileName, url });
      return;
    }

    void navigator.clipboard.writeText(url);
    this.notification.success('Enlace del perfil copiado.');
  }

  scrollTop(): void {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  private isZoneIndexable(zone: Zone): boolean {
    return (
      zone.indexable ??
      zone.profileCount >= this.siteConfig.number('catalog_index_threshold', 0)
    );
  }

  private updateRobots(): void {
    const zone = this.displayZone();
    if (zone) {
      this.meta.updateTag({
        name: 'robots',
        content: this.isZoneIndexable(zone) ? 'index,follow' : 'noindex,follow',
      });
      return;
    }

    const filtered =
      !!(
        this.search().trim() ||
        this.city().trim() ||
        this.zone() ||
        this.gender() !== null ||
        this.serviceId() !== null ||
        this.modalityId() !== null ||
        this.availableNow()
      );
    if (filtered) {
      this.meta.updateTag({ name: 'robots', content: 'noindex,follow' });
    } else {
      this.meta.removeTag('name="robots"');
    }
  }

  private logLoadError(message: string, error: unknown): void {
    if (typeof window === 'undefined') {
      const url =
        error && typeof error === 'object' && 'url' in error
          ? String((error as { url?: unknown }).url ?? '')
          : '';
      console.error(
        `[SSR] ${message}: no se pudo conectar con el backend${url ? ` en ${url}` : ''}. Verifica que el backend esté iniciado (API_INTERNAL_URL).`,
      );
      return;
    }
    console.error(message, error);
  }

  private loadZones(): void {
    this.zoneApi.getZones().subscribe({
      next: (zones) => {
        this.zones.set(zones);
        this.zonesReady.set(true);
        if (this.zone() && !zones.some((zone) => zone.slug === this.zone())) {
          void this.router.navigate(['/profiles'], { replaceUrl: true });
          return;
        }
        this.applyZoneMeta();
        if (!this.zone() && zones.length === 1) {
          this.resetAndLoad();
        }
      },
      error: (error: unknown) => {
        this.zones.set([]);
        this.zonesReady.set(true);
        this.applyZoneMeta();
        this.logLoadError('Error loading zones', error);
      },
    });
  }

  private applyZoneMeta(): void {
    const zone = this.displayZone();
    if (zone) {
      this.title.setTitle(zone.seoTitle ?? `${zone.name} | SweetScort`);
      this.meta.updateTag({
        name: 'description',
        content: zone.seoDescription ?? `Perfiles verificados en ${zone.name}.`,
      });
      this.meta.updateTag({
        name: 'robots',
        content: this.isZoneIndexable(zone) ? 'index,follow' : 'noindex,follow',
      });
      return;
    }

    const brand = this.siteConfig.value('brand_name', '');
    const directoryTitle = this.siteConfig.value('directory_title', '');
    this.title.setTitle(directoryTitle ? `${directoryTitle} | ${brand}` : brand);
    this.meta.updateTag({
      name: 'description',
      content: this.siteConfig.value('directory_description', ''),
    });
    this.updateRobots();
  }

  private resetAndLoad(): void {
    this.requestId++;
    this.page = 0;
    this.profiles.set([]);
    this.hasMore.set(true);
    this.error.set(null);
    this.loadingMore.set(false);
    this.loadPage(true);
  }

  private loadNext(): void {
    if (this.loading() || this.loadingMore() || !this.hasMore()) {
      return;
    }
    this.page++;
    this.loadPage(false);
  }

  private loadPage(reset: boolean): void {
    const currentRequest = this.requestId;

    if (reset) {
      this.loading.set(true);
    } else {
      this.loadingMore.set(true);
    }

    this.api
      .search(
        {
          search: this.search(),
          city: this.city(),
          gender: this.gender(),
          serviceId: this.serviceId(),
          modalityId: this.modalityId(),
          zone: this.queryZone(),
          availableNow: this.availableNow(),
        },
        this.page,
        this.pageSize,
      )
      .subscribe({
        next: (page) => {
          if (currentRequest !== this.requestId) {
            return;
          }
          const merged = reset
            ? [...page.content]
            : this.mergeUnique(this.profiles(), page.content);

          this.profiles.set(merged);
          this.total.set(page.totalElements);
          this.hasMore.set(this.page + 1 < page.totalPages);
          this.loading.set(false);
          this.loadingMore.set(false);
          this.updateRobots();
        },
        error: (error: unknown) => {
          if (currentRequest !== this.requestId) {
            return;
          }
          this.logLoadError('Error loading public profiles', error);
          this.error.set('No se pudieron cargar los perfiles. Intenta de nuevo.');
          this.loading.set(false);
          this.loadingMore.set(false);
        },
      });
  }

  private mergeUnique(
    current: PublicProfileSummary[],
    incoming: PublicProfileSummary[],
  ): PublicProfileSummary[] {
    const seen = new Set(current.map((profile) => profile.id));
    return [...current, ...incoming.filter((profile) => !seen.has(profile.id))];
  }

  private citySlug(value: string): string {
    return (value || '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/(^-|-$)/g, '');
  }

  private loadCatalogOptions(): void {
    this.catalogApi.searchByType(CatalogType.SERVICE).subscribe({
      next: (items) => this.services.set(items.map((item) => ({ id: item.id, label: item.name }))),
      error: (error: unknown) => this.logLoadError('Error loading service options', error),
    });

    this.catalogApi.searchByType(CatalogType.MODALITY).subscribe({
      next: (items) => this.modalities.set(items.map((item) => ({ id: item.id, label: item.name }))),
      error: (error: unknown) => this.logLoadError('Error loading modality options', error),
    });
  }
}
