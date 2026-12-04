import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, map, tap } from 'rxjs';
import { AdminProfileBulkResultDto } from '../models/admin-profile.dto';
import {
  AdminProfileDetail,
  AdminProfileOverview,
  AdminProfileQuery,
  AdminProfileStatusAudit,
  AdminProfileSummary,
  AdminProfileVerificationAudit,
  ProfileState,
  ProfileVerification,
} from '../models/admin-profile.model';
import { AdminProfilesApiService } from './admin-profiles-api.service';
import {
  toAdminProfileDetail,
  toAdminProfileStatusAudit,
  toAdminProfileSummary,
  toAdminProfileVerificationAudit,
} from './admin-profile.mapper';

/**
 * Única fuente de verdad de la vista admin de perfiles.
 * Las páginas solo leen signals y llaman acciones; no hablan con la API.
 */
@Injectable()
export class AdminProfilesStateService {
  private readonly api = inject(AdminProfilesApiService);

  private readonly profilesState = signal<AdminProfileSummary[]>([]);
  private readonly totalState = signal(0);
  private readonly overviewState = signal<AdminProfileOverview>({
    total: 0,
    active: 0,
    paused: 0,
    inactive: 0,
    draft: 0,
  });
  private readonly loadingState = signal(false);
  private readonly errorState = signal<string | null>(null);

  private readonly detailState = signal<AdminProfileDetail | null>(null);
  private readonly detailLoadingState = signal(false);
  private readonly detailErrorState = signal<string | null>(null);
  private readonly statusHistoryState = signal<AdminProfileStatusAudit[]>([]);
  private readonly statusHistoryLoadingState = signal(false);
  private readonly verificationHistoryState = signal<AdminProfileVerificationAudit[]>([]);
  private readonly verificationHistoryLoadingState = signal(false);

  private loaded = false;
  private lastQueryKey = '';
  private currentQuery: AdminProfileQuery | null = null;
  private listRequestId = 0;
  private detailRequestId = 0;
  private statusHistoryRequestId = 0;
  private verificationHistoryRequestId = 0;

  readonly profiles = this.profilesState.asReadonly();
  readonly total = this.totalState.asReadonly();
  readonly overview = this.overviewState.asReadonly();
  readonly loading = this.loadingState.asReadonly();
  readonly error = this.errorState.asReadonly();
  readonly detail = this.detailState.asReadonly();
  readonly detailLoading = this.detailLoadingState.asReadonly();
  readonly detailError = this.detailErrorState.asReadonly();
  readonly statusHistory = this.statusHistoryState.asReadonly();
  readonly statusHistoryLoading = this.statusHistoryLoadingState.asReadonly();
  readonly verificationHistory = this.verificationHistoryState.asReadonly();
  readonly verificationHistoryLoading = this.verificationHistoryLoadingState.asReadonly();

  load(query: AdminProfileQuery, force = false): void {
    const key = this.queryKey(query);

    if (
      !force &&
      key === this.lastQueryKey &&
      (this.loaded || this.loadingState())
    ) {
      return;
    }

    const requestId = ++this.listRequestId;

    this.lastQueryKey = key;
    this.currentQuery = query;
    this.loadingState.set(true);
    this.errorState.set(null);

    this.api.getPage(query).subscribe({
      next: (page) => {
        if (requestId !== this.listRequestId) {
          return;
        }
        this.profilesState.set(page.content.map(toAdminProfileSummary));
        this.totalState.set(page.totalElements);
        this.overviewState.set(page.overview);
        this.loaded = true;
      },
      error: (error: unknown) => {
        if (requestId !== this.listRequestId) {
          return;
        }
        console.error('Error loading admin profiles', error);
        this.errorState.set('Could not load profiles. Please try again.');
        this.loadingState.set(false);
      },
      complete: () => {
        if (requestId === this.listRequestId) {
          this.loadingState.set(false);
        }
      },
    });
  }

  loadDetail(id: string): void {
    if (!id) {
      this.clearDetail();
      return;
    }

    const requestId = ++this.detailRequestId;

    this.detailLoadingState.set(true);
    this.detailErrorState.set(null);
    this.detailState.set(null);

    this.api.getById(id).subscribe({
      next: (dto) => {
        if (requestId !== this.detailRequestId) {
          return;
        }
        this.detailState.set(toAdminProfileDetail(dto));
      },
      error: (error: unknown) => {
        if (requestId !== this.detailRequestId) {
          return;
        }

        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.detailState.set(null);
          this.detailErrorState.set(null);
          this.detailLoadingState.set(false);
          return;
        }

        console.error('Error loading admin profile detail', error);
        this.detailErrorState.set('Could not load this profile. Please try again.');
        this.detailLoadingState.set(false);
      },
      complete: () => {
        if (requestId === this.detailRequestId) {
          this.detailLoadingState.set(false);
        }
      },
    });
  }

  loadStatusHistory(id: string): void {
    const requestId = ++this.statusHistoryRequestId;

    this.statusHistoryLoadingState.set(true);
    this.statusHistoryState.set([]);

    this.api.getStatusHistory(id).subscribe({
      next: (dtos) => {
        if (requestId !== this.statusHistoryRequestId) {
          return;
        }
        this.statusHistoryState.set(dtos.map(toAdminProfileStatusAudit));
      },
      error: (error: unknown) => {
        if (requestId !== this.statusHistoryRequestId) {
          return;
        }
        console.error('Error loading profile status history', error);
        this.statusHistoryState.set([]);
      },
      complete: () => {
        if (requestId === this.statusHistoryRequestId) {
          this.statusHistoryLoadingState.set(false);
        }
      },
    });
  }

  loadVerificationHistory(id: string): void {
    const requestId = ++this.verificationHistoryRequestId;

    this.verificationHistoryLoadingState.set(true);
    this.verificationHistoryState.set([]);

    this.api.getVerificationHistory(id).subscribe({
      next: (dtos) => {
        if (requestId !== this.verificationHistoryRequestId) {
          return;
        }
        this.verificationHistoryState.set(dtos.map(toAdminProfileVerificationAudit));
      },
      error: (error: unknown) => {
        if (requestId !== this.verificationHistoryRequestId) {
          return;
        }
        console.error('Error loading verification history', error);
        this.verificationHistoryState.set([]);
      },
      complete: () => {
        if (requestId === this.verificationHistoryRequestId) {
          this.verificationHistoryLoadingState.set(false);
        }
      },
    });
  }

  changeVerification(
    id: string,
    status: ProfileVerification,
    reason?: string,
  ): Observable<AdminProfileSummary> {
    return this.api.updateVerification(id, status, reason).pipe(
      map(toAdminProfileSummary),
      tap((updated) => {
        this.profilesState.update((profiles) =>
          profiles.map((profile) => (profile.id === updated.id ? updated : profile)),
        );
        this.detailState.update((detail) => {
          if (!detail || detail.id !== updated.id) {
            return detail;
          }
          return { ...detail, ...updated };
        });
        this.loadVerificationHistory(updated.id);
      }),
    );
  }

  changeStatus(id: string, status: ProfileState): Observable<AdminProfileSummary> {
    return this.api.updateStatus(id, status).pipe(
      map(toAdminProfileSummary),
      tap((updated) => {
        const previousStatus =
          this.profiles().find((profile) => profile.id === updated.id)?.status ??
          this.detail()?.status;

        if (previousStatus && previousStatus !== updated.status) {
          this.overviewState.update((overview) => {
            const next = { ...overview };
            const previousKey = this.overviewKey(previousStatus);
            const nextKey = this.overviewKey(updated.status);
            next[previousKey] = Math.max(0, next[previousKey] - 1);
            next[nextKey] += 1;
            return next;
          });
        }

        const existed = this.profiles().some(
          (profile) => profile.id === updated.id,
        );
        const filteredOut =
          this.currentQuery !== null &&
          this.currentQuery.status !== 'ALL' &&
          updated.status !== this.currentQuery.status;

        if (filteredOut) {
          if (existed) {
            this.profilesState.update((profiles) =>
              profiles.filter((profile) => profile.id !== updated.id),
            );
            this.totalState.update((total) => Math.max(0, total - 1));
          }
        } else {
          this.profilesState.update((profiles) =>
            profiles.map((profile) =>
              profile.id === updated.id ? updated : profile,
            ),
          );
        }

        this.detailState.update((detail) => {
          if (!detail || detail.id !== updated.id) {
            return detail;
          }
          return { ...detail, ...updated };
        });

        if (this.detail()?.id === updated.id) {
          this.loadStatusHistory(updated.id);
        }
      }),
    );
  }

  clearDetail(): void {
    this.detailRequestId++;
    this.statusHistoryRequestId++;
    this.verificationHistoryRequestId++;
    this.detailState.set(null);
    this.detailErrorState.set(null);
    this.detailLoadingState.set(false);
    this.statusHistoryState.set([]);
    this.statusHistoryLoadingState.set(false);
    this.verificationHistoryState.set([]);
    this.verificationHistoryLoadingState.set(false);
  }

  bulkChangeStatus(
    ids: string[],
    status: ProfileState,
    reason?: string,
  ): Observable<AdminProfileBulkResultDto> {
    return this.api.bulkUpdateStatus(ids, status, reason).pipe(
      tap(() => this.refresh()),
    );
  }

  refresh(): void {
    if (this.currentQuery) {
      this.load(this.currentQuery, true);
    }
  }

  exportCsv(query: AdminProfileQuery): Observable<Blob> {
    return this.api.exportCsv(query);
  }

  private queryKey(query: AdminProfileQuery): string {
    return [
      query.search.trim().toLowerCase(),
      query.status,
      query.accountType,
      query.verificationStatus ?? 'ALL',
      query.page,
      query.size,
    ].join('|');
  }

  private overviewKey(
    status: ProfileState,
  ): 'active' | 'paused' | 'inactive' | 'draft' {
    switch (status) {
      case 'ACTIVE':
        return 'active';
      case 'PAUSED':
        return 'paused';
      case 'INACTIVE':
        return 'inactive';
      default:
        return 'draft';
    }
  }
}
