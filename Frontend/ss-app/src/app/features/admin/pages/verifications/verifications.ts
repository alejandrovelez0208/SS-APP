import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { DomSanitizer, SafeUrl } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import {
  AdminVerification,
  AdminVerificationsApiService,
  VerificationDocument,
  VerificationLevel,
  VerificationRequestStatus,
} from '../../data-access/admin-verifications-api.service';

type StatusFilter = VerificationRequestStatus | 'ALL';
type LevelFilter = VerificationLevel | 'ALL';
type QueueFilter = 'ALL' | 'ONLY';

@Component({
  selector: 'app-admin-verifications',
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule,
    RouterLink,
  ],
  templateUrl: './verifications.html',
  styleUrls: [
    '../../styles/admin-page.css',
    '../../styles/admin-material.css',
    './verifications.css',
  ],
})
export class AdminVerifications implements OnInit, OnDestroy {
  private readonly api = inject(AdminVerificationsApiService);
  private readonly dialog = inject(DialogService);
  private readonly notification = inject(NotificationService);
  private readonly sanitizer = inject(DomSanitizer);

  readonly pageSize = 20;
  readonly rows = signal<AdminVerification[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly pageIndex = signal(0);

  readonly status = signal<StatusFilter>('PENDING');
  readonly level = signal<LevelFilter>('ALL');
  readonly queue = signal<QueueFilter>('ALL');
  readonly search = signal('');

  readonly statuses: StatusFilter[] = ['PENDING', 'APPROVED', 'REJECTED', 'ALL'];
  readonly levels: LevelFilter[] = ['ALL', 'ACCOUNT', 'PROFILE'];
  readonly queues: QueueFilter[] = ['ALL', 'ONLY'];

  readonly selected = signal<AdminVerification | null>(null);
  readonly selectedLoading = signal(false);
  readonly previews = signal<Record<number, SafeUrl>>({});
  readonly previewErrors = signal<Set<number>>(new Set());
  readonly rejectionReason = signal('');
  readonly escalationReason = signal('');

  private objectUrls: string[] = [];

  ngOnInit(): void {
    this.load();
  }

  ngOnDestroy(): void {
    this.releasePreviews();
  }

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.load();
  }

  updateStatus(value: StatusFilter): void {
    this.status.set(value);
    this.pageIndex.set(0);
    this.selected.set(null);
    this.load();
  }

  updateLevel(value: LevelFilter): void {
    this.level.set(value);
    this.pageIndex.set(0);
    this.selected.set(null);
    this.load();
  }

  updateQueue(value: QueueFilter): void {
    this.queue.set(value);
    this.pageIndex.set(0);
    this.selected.set(null);
    this.load();
  }

  updateSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
    this.pageIndex.set(0);
    this.selected.set(null);
    this.load();
  }

  retry(): void {
    this.load();
  }

  open(item: AdminVerification): void {
    this.releasePreviews();
    this.rejectionReason.set('');
    this.escalationReason.set('');
    this.selected.set(item);
    this.selectedLoading.set(true);

    this.api.getDetail(item.id).subscribe({
      next: (detail) => {
        this.selected.set(detail);
        this.selectedLoading.set(false);
        this.loadPreviews(detail);
      },
      error: (error: unknown) => {
        console.error('Error loading verification detail', error);
        this.selectedLoading.set(false);
        this.notification.error('Could not load the verification detail.');
      },
    });
  }

  closeDetail(): void {
    this.releasePreviews();
    this.selected.set(null);
  }

  approve(): void {
    const item = this.selected();
    if (!item || this.busy()) {
      return;
    }

    this.dialog
      .openConfirmation(
        'Approve verification?',
        `The identity of ${item.profileName ?? item.accountName ?? 'this account'} will be approved.`,
        'Approve',
        'Cancel',
        'info',
      )
      .subscribe((confirmed) => {
        if (confirmed) {
          this.decide(item, 'APPROVED');
        }
      });
  }

  reject(): void {
    const item = this.selected();
    if (!item || this.busy()) {
      return;
    }
    if (!this.rejectionReason().trim()) {
      this.notification.error('Please write a rejection reason.');
      return;
    }

    this.dialog
      .openConfirmation(
        'Reject verification?',
        'The person will have to submit a new verification request.',
        'Reject',
        'Cancel',
        'danger',
      )
      .subscribe((confirmed) => {
        if (confirmed) {
          this.decide(item, 'REJECTED', this.rejectionReason().trim());
        }
      });
  }

  escalate(): void {
    const item = this.selected();
    if (!item || this.busy() || item.escalated) {
      return;
    }

    this.dialog
      .openConfirmation(
        'Escalate to an administrator?',
        'The request stays pending and is flagged for a senior review.',
        'Escalate',
        'Cancel',
        'warning',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }

        this.busy.set(true);
        this.api.escalate(item.id, this.escalationReason().trim() || undefined).subscribe({
          next: (updated) => {
            this.busy.set(false);
            this.selected.set(updated);
            this.notification.success('Verification escalated.');
            this.load();
          },
          error: (error: unknown) => {
            this.busy.set(false);
            console.error('Error escalating verification', error);
            this.notification.error('Could not escalate the verification.');
          },
        });
      });
  }

  documentLabel(document: VerificationDocument): string {
    switch (document.kind) {
      case 'DOCUMENT_FRONT':
        return 'Document front';
      case 'DOCUMENT_BACK':
        return 'Document back';
      default:
        return 'Selfie';
    }
  }

  isImage(document: VerificationDocument): boolean {
    return (document.contentType ?? '').startsWith('image/');
  }

  private decide(
    item: AdminVerification,
    status: 'APPROVED' | 'REJECTED',
    reason?: string,
  ): void {
    this.busy.set(true);
    this.api.decide(item.id, status, reason).subscribe({
      next: () => {
        this.busy.set(false);
        this.notification.success(
          status === 'APPROVED' ? 'Verification approved.' : 'Verification rejected.',
        );
        this.closeDetail();
        this.load();
      },
      error: (error: unknown) => {
        this.busy.set(false);
        console.error('Error deciding verification', error);
        this.notification.error('Could not update the verification.');
      },
    });
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api
      .getPage(
        this.pageIndex(),
        this.pageSize,
        this.status(),
        this.level(),
        this.queue(),
        this.search(),
      )
      .subscribe({
        next: (page) => {
          this.rows.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          console.error('Error loading verifications', error);
          this.error.set('Could not load the verification queue.');
          this.loading.set(false);
        },
      });
  }

  private loadPreviews(item: AdminVerification): void {
    for (const document of item.documents ?? []) {
      this.api.getDocument(item.id, document.id).subscribe({
        next: (blob) => {
          const url = URL.createObjectURL(blob);
          this.objectUrls.push(url);
          this.previews.update((current) => ({
            ...current,
            [document.id]: this.sanitizer.bypassSecurityTrustUrl(url),
          }));
        },
        error: (error: unknown) => {
          console.error('Error loading verification document', document.id, error);
          this.previewErrors.update((current) => new Set(current).add(document.id));
        },
      });
    }
  }

  private releasePreviews(): void {
    for (const url of this.objectUrls) {
      URL.revokeObjectURL(url);
    }
    this.objectUrls = [];
    this.previews.set({});
    this.previewErrors.set(new Set());
  }
}
