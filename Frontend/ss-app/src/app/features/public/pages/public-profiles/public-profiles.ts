import {
  AfterViewInit,
  Component,
  DestroyRef,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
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
import { RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { CatalogType } from '@shared/models/catalog.model';
import { CatalogApiService } from '@shared/services/catalogs/catalog-api.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { environment } from 'environments/environment';
import { debounceTime, Subject } from 'rxjs';
import { DEMO_PROFILES } from '../../data-access/demo-profiles';
import { FavoritesService } from '../../data-access/favorites.service';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import {
  CatalogOption,
  PublicProfileGender,
  PublicProfileSummary,
} from '../../models/public-profile.model';

@Component({
  selector: 'app-public-profiles',
  imports: [
    BrandLogo,
    CurrencyPipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    RouterLink,
  ],
  templateUrl: './public-profiles.html',
  styleUrls: ['./public-profiles.css'],
})
export class PublicProfiles implements OnInit, AfterViewInit, OnDestroy {
  private readonly api = inject(PublicProfileApiService);
  private readonly catalogApi = inject(CatalogApiService);
  private readonly favoritesService = inject(FavoritesService);
  private readonly notification = inject(NotificationService);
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
  readonly city = signal('');
  readonly gender = signal<PublicProfileGender | null>(null);
  readonly serviceId = signal<number | null>(null);
  readonly modalityId = signal<number | null>(null);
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

  readonly genderOptions: Array<{ value: PublicProfileGender | null; label: string }> = [
    { value: null, label: 'All genders' },
    { value: 'FEMALE', label: 'Female' },
    { value: 'MALE', label: 'Male' },
    { value: 'NON_BINARY', label: 'Non-binary' },
    { value: 'OTHER', label: 'Other' },
  ];

  constructor() {
    this.filtersInput$
      .pipe(debounceTime(350), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.resetAndLoad());
  }

  ngOnInit(): void {
    this.title.setTitle('Discover profiles | SweetScort');
    this.meta.updateTag({
      name: 'description',
      content:
        'Explore verified independent and agency profiles. Filter by city, service and modality.',
    });
    this.loadCatalogOptions();
    this.resetAndLoad();
  }

  ngAfterViewInit(): void {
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

  clearFilters(): void {
    this.search.set('');
    this.city.set('');
    this.gender.set(null);
    this.serviceId.set(null);
    this.modalityId.set(null);
    this.resetAndLoad();
  }

  retry(): void {
    this.resetAndLoad();
  }

  isFavorite(id: string): boolean {
    return this.favorites().has(id);
  }

  toggleFavorite(event: Event, profile: PublicProfileSummary): void {
    event.preventDefault();
    event.stopPropagation();
    const active = this.favoritesService.toggle(profile.id);
    this.notification.success(active ? 'Added to favorites.' : 'Removed from favorites.');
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

  initial(name: string): string {
    return name.charAt(0).toUpperCase();
  }

  share(event: Event, profile: PublicProfileSummary): void {
    event.preventDefault();
    event.stopPropagation();

    const url = `${window.location.origin}/profiles/${profile.id}`;
    if (navigator.share) {
      void navigator.share({ title: profile.profileName, url });
      return;
    }

    void navigator.clipboard.writeText(url);
    this.notification.success('Profile link copied.');
  }

  scrollTop(): void {
    window.scrollTo({ top: 0, behavior: 'smooth' });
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
        },
        this.page,
        this.pageSize,
      )
      .subscribe({
        next: (page) => {
          if (currentRequest !== this.requestId) {
            return;
          }

          const noFilters =
            !this.search().trim() &&
            !this.city().trim() &&
            this.gender() === null &&
            this.serviceId() === null &&
            this.modalityId() === null;
          const demo =
            environment.demoProfiles && reset && noFilters ? DEMO_PROFILES : [];

          const merged = reset
            ? [...page.content, ...demo]
            : this.mergeUnique(this.profiles(), page.content);

          this.profiles.set(merged);
          this.total.set(page.totalElements + demo.length);
          this.hasMore.set(this.page + 1 < page.totalPages);
          this.loading.set(false);
          this.loadingMore.set(false);
        },
        error: (error: unknown) => {
          if (currentRequest !== this.requestId) {
            return;
          }
          console.error('Error loading public profiles', error);
          this.error.set('Could not load profiles. Please try again.');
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

  private loadCatalogOptions(): void {
    this.catalogApi.searchByType(CatalogType.SERVICE).subscribe({
      next: (items) => this.services.set(items.map((item) => ({ id: item.id, label: item.name }))),
      error: (error: unknown) => console.error('Error loading service options', error),
    });

    this.catalogApi.searchByType(CatalogType.MODALITY).subscribe({
      next: (items) => this.modalities.set(items.map((item) => ({ id: item.id, label: item.name }))),
      error: (error: unknown) => console.error('Error loading modality options', error),
    });
  }
}
