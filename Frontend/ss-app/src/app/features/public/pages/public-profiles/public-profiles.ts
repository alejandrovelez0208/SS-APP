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
import { RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { debounceTime, distinctUntilChanged, Subject } from 'rxjs';
import { PublicProfileApiService } from '../../data-access/public-profile-api.service';
import {
  PublicProfileGender,
  PublicProfileSummary,
} from '../../models/public-profile.model';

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
  private readonly destroyRef = inject(DestroyRef);
  private readonly filtersInput$ = new Subject<void>();

  readonly pageSize = 12;
  readonly search = signal('');
  readonly city = signal('');
  readonly gender = signal<PublicProfileGender | null>(null);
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

  private loadPage(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api
      .search(
        { search: this.search(), city: this.city(), gender: this.gender() },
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
