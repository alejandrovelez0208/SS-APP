import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { PageResponse } from '@shared/models/page.model';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export type TransferStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'ESCALATED';

export interface AdminProfileTransfer {
  id: number;
  profileId: number;
  profileName: string;
  fromAccountName: string;
  fromAccountEmail: string | null;
  toAccountName: string;
  toAccountEmail: string | null;
  requestedByEmail: string;
  reason: string | null;
  status: TransferStatus;
  createdAt: string;
  resolvedAt: string | null;
  resolvedBy: string | null;
  resolutionNote: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminTransfersApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/profile-transfers`;

  getPage(
    page: number,
    size: number,
    status: TransferStatus | 'ALL' = 'ESCALATED',
  ): Observable<PageResponse<AdminProfileTransfer>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status !== 'ALL') {
      params = params.set('status', status);
    }
    return this.http.get<PageResponse<AdminProfileTransfer>>(this.apiUrl, { params });
  }

  decide(id: number, approved: boolean, note?: string): Observable<AdminProfileTransfer> {
    return this.http.patch<AdminProfileTransfer>(`${this.apiUrl}/${id}/decision`, {
      approved,
      note,
    });
  }
}
