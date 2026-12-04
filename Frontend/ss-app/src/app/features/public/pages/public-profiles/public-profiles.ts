import {
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { Meta, Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { debounceTime, distinctUntilChanged, Subject } from 'rxjs';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import {
  CatalogOption,
  PublicProfileGender,
  PublicProfileSummary,
} from '../../models/public-profile.model';
import { CatalogApiService } from '@shared/services/catalogs/catalog-api.service';
import { CatalogType } from '@shared/models/catalog.model';

@Component({
  selector: 'app-public-profiles',
  imports: [
    BrandLogo,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule,
    RouterLink,
  ],
  templateUrl: './public-profiles.html',
  styleUrls: ['./public-profiles.css'],
})
export class PublicProfiles implements OnInit {
  private readonly api = inject(PublicProfileApiService);
  private readonly catalogApi = inject(CatalogApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly filtersInput$ = new Subject<void>();

  readonly pageSize = 12;
  readonly search = signal('');
  readonly city = signal('');
  readonly gender = signal<PublicProfileGender | null>(null);
  readonly serviceId = signal<number | null>(null);
  readonly modalityId = signal<number | null>(null);
  readonly services = signal<CatalogOption[]>([]);
  readonly modalities = signal<CatalogOption[]>([]);
  readonly pageIndex = signal(0);
  readonly profiles = signal<PublicProfileSummary[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  readonly genderOptions: Array<{ value: PublicProfileGender | null; label: string }> = [
    { value: null, label: 'All genders' },
    { value: 'FEMALE', label: 'Female' },
    { value: 'MALE', label: 'Male' },
    { value: 'NON_BINARY', label: 'Non-binary' },
    { value: 'OTHER', label: 'Other' },
  ];

  constructor() {
    this.filtersInput$
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => {
        this.pageIndex.set(0);
        this.loadPage();
      });
  }

  ngOnInit(): void {
    this.title.setTitle('Discover profiles | SweetScort');
    this.meta.updateTag({
      name: 'description',
      content: 'Browse active, verified profiles on SweetScort.',
    });
    this.loadCatalogOptions();
    this.loadPage();
  }

  updateService(value: number | null): void {
    this.serviceId.set(value);
    this.pageIndex.set(0);
    this.loadPage();
  }

  updateModality(value: number | null): void {
    this.modalityId.set(value);
    this.pageIndex.set(0);
    this.loadPage();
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
    this.pageIndex.set(0);
    this.loadPage();
  }

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.loadPage();
  }

  retry(): void {
    this.loadPage();
  }

  initial(name: string): string {
    return name.charAt(0).toUpperCase();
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

  private loadPage(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api
      .search(
        {
          search: this.search(),
          city: this.city(),
          gender: this.gender(),
          serviceId: this.serviceId(),
          modalityId: this.modalityId(),
        },
        this.pageIndex(),
        this.pageSize,
      )
      .subscribe({
        next: (page) => {
          this.profiles.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          console.error('Error loading public profiles', error);
          this.error.set('Could not load profiles. Please try again.');
          this.loading.set(false);
        },
      });
  }
}
