import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import {
  AdminProfileTransfer,
  AdminTransfersApiService,
  TransferStatus,
} from '../../data-access/admin-transfers-api.service';

@Component({
  selector: 'app-admin-transfers',
  imports: [
    DatePipe,
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatSelectModule,
    RouterLink,
  ],
  templateUrl: './transfers.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './transfers.css'],
})
export class AdminTransfers implements OnInit {
  private readonly api = inject(AdminTransfersApiService);
  private readonly dialog = inject(DialogService);
  private readonly notification = inject(NotificationService);

  readonly pageSize = 20;
  readonly rows = signal<AdminProfileTransfer[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly pageIndex = signal(0);
  readonly status = signal<TransferStatus | 'ALL'>('ESCALATED');
  readonly statuses: Array<TransferStatus | 'ALL'> = ['ESCALATED', 'PENDING', 'APPROVED', 'REJECTED', 'ALL'];

  ngOnInit(): void {
    this.load();
  }

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.load();
  }

  updateStatus(value: TransferStatus | 'ALL'): void {
    this.status.set(value);
    this.pageIndex.set(0);
    this.load();
  }

  retry(): void {
    this.load();
  }

  isOpen(transfer: AdminProfileTransfer): boolean {
    return transfer.status === 'PENDING' || transfer.status === 'ESCALATED';
  }

  decide(transfer: AdminProfileTransfer, approved: boolean): void {
    this.dialog
      .openConfirmation(
        approved ? 'Approve transfer?' : 'Reject transfer?',
        approved
          ? `"${transfer.profileName}" will move to ${transfer.toAccountName}.`
          : `"${transfer.profileName}" will stay in ${transfer.fromAccountName}.`,
        approved ? 'Approve' : 'Reject',
        'Cancel',
        approved ? 'info' : 'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }

        this.busy.set(true);
        this.api.decide(transfer.id, approved).subscribe({
          next: () => {
            this.busy.set(false);
            this.notification.success(approved ? 'Transfer approved.' : 'Transfer rejected.');
            this.load();
          },
          error: (error: unknown) => {
            this.busy.set(false);
            console.error('Error deciding transfer', error);
            this.notification.error('Could not update the transfer.');
          },
        });
      });
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.getPage(this.pageIndex(), this.pageSize, this.status()).subscribe({
      next: (page) => {
        this.rows.set(page.content);
        this.total.set(page.totalElements);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading transfers', error);
        this.error.set('Could not load transfer requests.');
        this.loading.set(false);
      },
    });
  }
}
