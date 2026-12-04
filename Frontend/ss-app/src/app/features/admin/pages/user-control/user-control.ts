import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatTableModule } from '@angular/material/table';
import { Subject, debounceTime } from 'rxjs';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AccountStatusChip } from '../../components/account-status-chip/account-status-chip';
import { RoleBadge } from '../../components/role-badge/role-badge';
import {
  AccountRole,
  AccountStatus,
  DirectoryRow,
  canChangeAccountStatus,
} from '../../models/admin-account.model';
import { AdminAccountsStateService } from '../../data-access/admin-accounts.state.service';

@Component({
  selector: 'app-admin-user-control',
  imports: [
    AccountStatusChip,
    DatePipe,
    MatButtonModule,
    MatChipsModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatTableModule,
    RoleBadge,
  ],
  templateUrl: './user-control.html',
  styleUrls: [
    '../../styles/admin-page.css',
    '../../styles/admin-material.css',
    './user-control.css',
  ],
})
export class UserControl implements OnInit {
  private readonly accountsService = inject(AdminAccountsStateService);
  private readonly dialogService = inject(DialogService);
  private readonly notificationService = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly searchInput$ = new Subject<void>();

  readonly pageSize = 5;
  readonly displayedColumns = ['email', 'role', 'lastLogin', 'status', 'action'];
  readonly search = signal('');
  readonly status = signal<AccountStatus | 'ALL'>('ALL');
  readonly role = signal<AccountRole | 'ALL'>('ALL');
  readonly pageIndex = signal(0);
  readonly statusOptions: Array<AccountStatus | 'ALL'> = ['ALL', 'ACTIVE', 'INACTIVE'];
  readonly roleOptions: Array<AccountRole | 'ALL'> = ['ALL', 'ADMIN', 'USERS'];
  readonly canChangeStatus = canChangeAccountStatus;
  readonly loading = this.accountsService.loading;
  readonly error = this.accountsService.error;
  readonly accounts = this.accountsService.accounts;
  readonly total = this.accountsService.total;

  constructor() {
    this.searchInput$
      .pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef))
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
    this.searchInput$.next();
  }

  updateStatus(status: AccountStatus | 'ALL'): void {
    this.status.set(status);
    this.pageIndex.set(0);
    this.loadPage();
  }

  updateRole(role: AccountRole | 'ALL'): void {
    this.role.set(role);
    this.pageIndex.set(0);
    this.loadPage();
  }

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.loadPage();
  }

  clearFilters(): void {
    this.search.set('');
    this.status.set('ALL');
    this.role.set('ALL');
    this.pageIndex.set(0);
    this.loadPage();
  }

  changeStatus(account: DirectoryRow): void {
    if (!this.canChangeStatus(account)) return;

    if (account.status === 'ACTIVE') {
      this.dialogService
        .openConfirmation(
          'Deactivate account?',
          'This user will not be able to sign in until reactivated.',
          'Deactivate',
          'Cancel',
          'danger',
        )
        .subscribe((confirmed) => {
          if (confirmed) {
            this.updateAccountStatus(account, 'INACTIVE');
          }
        });
      return;
    }

    this.updateAccountStatus(account, 'ACTIVE');
  }

  retry(): void {
    this.loadPage();
  }

  private loadPage(): void {
    this.accountsService.loadPage({
      search: this.search(),
      status: this.status(),
      role: this.role(),
      page: this.pageIndex(),
      size: this.pageSize,
    });
  }

  private updateAccountStatus(account: DirectoryRow, status: AccountStatus): void {
    this.accountsService.changeStatus(account.id, status).subscribe({
      next: () => {
        this.notificationService.success(
          status === 'ACTIVE' ? 'Account activated.' : 'Account deactivated.',
        );
      },
      error: (error: unknown) => {
        console.error('Error updating account status', error);
        this.notificationService.error('Could not update the account status.');
      },
    });
  }
}
