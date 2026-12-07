import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Subject, debounceTime } from 'rxjs';
import { AccountStatusChip } from '../../components/account-status-chip/account-status-chip';
import { AccountStatus } from '../../models/admin-account.model';
import { AdminAccountsStateService } from '../../data-access/admin-accounts.state.service';

@Component({
  selector: 'app-admin-accounts',
  imports: [
    AccountStatusChip,
    MatButtonModule,
    MatChipsModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatTableModule,
    RouterLink,
  ],
  templateUrl: './accounts.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './accounts.css'],
})
export class Accounts implements OnInit {
  private readonly accountsService = inject(AdminAccountsStateService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly searchInput$ = new Subject<void>();

  readonly pageSize = 5;
  readonly displayedColumns = ['name', 'email', 'type', 'status', 'view'];
  readonly search = signal('');
  readonly status = signal<AccountStatus | 'ALL'>('ALL');
  readonly statusOptions: Array<AccountStatus | 'ALL'> = ['ALL', 'ACTIVE', 'INACTIVE'];
  readonly pageIndex = signal(0);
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

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.loadPage();
  }

  clearFilters(): void {
    this.search.set('');
    this.status.set('ALL');
    this.pageIndex.set(0);
    this.loadPage();
  }

  initial(username: string): string {
    return username.charAt(0).toUpperCase();
  }

  accountTypeLabel(accountType: string | null): string {
    switch (accountType) {
      case 'INDEPENDENT':
        return 'Independent';
      case 'AGENCY':
        return 'Studio';
      case 'MEMBER':
        return 'Member';
      default:
        return 'â€”';
    }
  }

  retry(): void {
    this.loadPage();
  }

  private loadPage(): void {
    this.accountsService.loadPage({
      search: this.search(),
      status: this.status(),
      role: 'ALL',
      page: this.pageIndex(),
      size: this.pageSize,
    });
  }
}
