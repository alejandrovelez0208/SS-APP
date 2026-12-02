import { CurrencyPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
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
  private readonly api = inject(PublicProfileApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly profile = signal<PublicProfileDetail | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const id = params.get('id');
        if (id) {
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

  private load(id: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.profile.set(null);

    this.api.getById(id).subscribe({
      next: (profile) => {
        this.profile.set(profile);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading public profile', error);
        this.error.set('Profile not found or not available.');
        this.loading.set(false);
      },
    });
  }
}
