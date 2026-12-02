import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AdminPhotosApiService } from '../../data-access/admin-photos-api.service';
import {
  toAdminPhotoModeration,
} from '../../data-access/admin-profile.mapper';
import {
  AdminPhotoModeration,
  ModerationState,
} from '../../models/admin-profile.model';

@Component({
  selector: 'app-admin-photo-moderation',
  imports: [DatePipe, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './photo-moderation.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './photo-moderation.css'],
})
export class AdminPhotoModerationPage implements OnInit {
  private readonly api = inject(AdminPhotosApiService);
  private readonly dialog = inject(DialogService);
  private readonly notification = inject(NotificationService);

  readonly photos = signal<AdminPhotoModeration[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly busyIds = signal<Set<string>>(new Set());

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.getPending().subscribe({
      next: (dtos) => {
        this.photos.set(dtos.map(toAdminPhotoModeration));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading pending photos', error);
        this.error.set('Could not load pending photos. Please try again.');
        this.loading.set(false);
      },
    });
  }

  approve(photo: AdminPhotoModeration): void {
    this.updateModeration(photo, 'APPROVED');
  }

  reject(photo: AdminPhotoModeration): void {
    this.dialog
      .openConfirmation(
        'Reject photo?',
        `The photo of "${photo.profileName}" will be rejected and hidden from the public profile.`,
        'Reject',
        'Cancel',
        'danger',
      )
      .subscribe((confirmed) => {
        if (confirmed) {
          this.updateModeration(photo, 'REJECTED', 'Rejected by moderator');
        }
      });
  }

  isBusy(photo: AdminPhotoModeration): boolean {
    return this.busyIds().has(photo.id);
  }

  private updateModeration(
    photo: AdminPhotoModeration,
    status: ModerationState,
    reason?: string,
  ): void {
    this.setBusy(photo.id, true);

    this.api.updateModeration(photo.id, status, reason).subscribe({
      next: () => {
        this.setBusy(photo.id, false);
        this.photos.update((photos) =>
          photos.filter((item) => item.id !== photo.id),
        );
        this.notification.success(
          status === 'APPROVED' ? 'Photo approved.' : 'Photo rejected.',
        );
      },
      error: (error: unknown) => {
        this.setBusy(photo.id, false);
        console.error('Error moderating photo', error);
        this.notification.error('Could not moderate the photo. Please try again.');
      },
    });
  }

  private setBusy(id: string, busy: boolean): void {
    this.busyIds.update((ids) => {
      const next = new Set(ids);
      if (busy) {
        next.add(id);
      } else {
        next.delete(id);
      }
      return next;
    });
  }
}
