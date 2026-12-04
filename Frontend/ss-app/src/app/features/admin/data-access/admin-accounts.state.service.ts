import { Injectable, inject, signal } from '@angular/core';
import { Observable, map, tap, throwError } from 'rxjs';
import {
  AccountPageQuery,
  AccountStatus,
  DirectoryRow,
  UserDetailDto,
  UserOverview,
  canChangeAccountStatus,
} from '../models/admin-account.model';
import { AdminDirectoryApiService } from './admin-directory-api-service';
import { toDirectoryRow } from './admin-directory.mapper';

/**
 * Estado compartido del directorio de usuarios.
 *
 * Accounts y User Control consumen la misma instancia (provista en el shell)
 * y piden su propia página al backend. El overview se calcula en el servidor.
 */
@Injectable()
export class AdminAccountsStateService {
  private readonly api = inject(AdminDirectoryApiService);

  private readonly rowsState = signal<DirectoryRow[]>([]);
  private readonly totalState = signal(0);
  private readonly overviewState = signal<UserOverview>({ total: 0, active: 0, inactive: 0 });
  private readonly loadingState = signal(false);
  private readonly errorState = signal<string | null>(null);

  private requestId = 0;

  readonly accounts = this.rowsState.asReadonly();
  readonly total = this.totalState.asReadonly();
  readonly overview = this.overviewState.asReadonly();
  readonly loading = this.loadingState.asReadonly();
  readonly error = this.errorState.asReadonly();

  loadPage(query: AccountPageQuery): void {
    const currentRequest = ++this.requestId;

    this.loadingState.set(true);
    this.errorState.set(null);

    this.api.getUsersPage(query).subscribe({
      next: (page) => {
        if (currentRequest !== this.requestId) {
          return;
        }
        this.rowsState.set(page.content.map(toDirectoryRow));
        this.totalState.set(page.totalElements);
      },
      error: (error: unknown) => {
        if (currentRequest !== this.requestId) {
          return;
        }
        console.error('Error loading directory users', error);
        this.errorState.set('Could not load users. Please try again.');
        this.loadingState.set(false);
      },
      complete: () => {
        if (currentRequest === this.requestId) {
          this.loadingState.set(false);
        }
      },
    });
  }

  loadOverview(): void {
    this.api.getOverview().subscribe({
      next: (overview) => this.overviewState.set(overview),
      error: (error: unknown) => {
        console.error('Error loading user overview', error);
      },
    });
  }

  getUserDetail(id: string): Observable<UserDetailDto> {
    return this.api.getUserById(id);
  }

  changeStatus(id: string, status: AccountStatus): Observable<DirectoryRow> {
    const account = this.accounts().find((row) => row.id === id);
    if (account && !canChangeAccountStatus(account)) {
      return throwError(() => new Error("Admin accounts can't be deactivated."));
    }

    return this.api.updateStatus(id, status === 'ACTIVE').pipe(
      map(toDirectoryRow),
      tap((updated) => {
        let previousStatus: AccountStatus | undefined;
        this.rowsState.update((rows) =>
          rows.map((row) => {
            if (row.id !== updated.id) {
              return row;
            }
            previousStatus = row.status;
            return updated;
          }),
        );

        if (previousStatus && previousStatus !== updated.status) {
          this.overviewState.update((overview) => {
            const next = { ...overview };
            if (updated.status === 'ACTIVE') {
              next.active += 1;
              next.inactive = Math.max(0, next.inactive - 1);
            } else {
              next.inactive += 1;
              next.active = Math.max(0, next.active - 1);
            }
            return next;
          });
        }
      }),
    );
  }
}
