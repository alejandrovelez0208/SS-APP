import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';
import {
  AdminProfileDetailDto,
  AdminProfileBulkResultDto,
  AdminProfilePageDto,
  AdminProfileStatusAuditDto,
  AdminProfileSummaryDto,
  AdminProfileVerificationAuditDto,
} from '../models/admin-profile.dto';
import {
  AdminProfileQuery,
  ProfileState,
  ProfileVerification,
} from '../models/admin-profile.model';

/**
 * Consume los endpoints admin de perfiles.
 * Devuelve DTOs; el mapeo a modelos de vista queda en el state service.
 */
@Injectable({
  providedIn: 'root',
})
export class AdminProfilesApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/profiles`;

  getPage(query: AdminProfileQuery): Observable<AdminProfilePageDto> {
    let params = new HttpParams()
      .set('page', query.page)
      .set('size', query.size);

    const search = query.search.trim();
    if (search) {
      params = params.set('search', search);
    }
    if (query.accountType !== 'ALL') {
      params = params.set('accountType', query.accountType);
    }
    if (query.status !== 'ALL') {
      params = params.set('status', query.status);
    }
    if (query.verificationStatus && query.verificationStatus !== 'ALL') {
      params = params.set('verificationStatus', query.verificationStatus);
    }

    return this.http.get<AdminProfilePageDto>(`${this.apiUrl}/page`, { params });
  }

  exportCsv(query: AdminProfileQuery): Observable<Blob> {
    let params = new HttpParams();

    const search = query.search.trim();
    if (search) {
      params = params.set('search', search);
    }
    if (query.accountType !== 'ALL') {
      params = params.set('accountType', query.accountType);
    }
    if (query.status !== 'ALL') {
      params = params.set('status', query.status);
    }
    if (query.verificationStatus && query.verificationStatus !== 'ALL') {
      params = params.set('verificationStatus', query.verificationStatus);
    }

    return this.http.get(`${this.apiUrl}/export`, { params, responseType: 'blob' });
  }

  getById(id: string): Observable<AdminProfileDetailDto> {
    return this.http.get<AdminProfileDetailDto>(`${this.apiUrl}/${id}`);
  }

  getStatusHistory(id: string): Observable<AdminProfileStatusAuditDto[]> {
    return this.http.get<AdminProfileStatusAuditDto[]>(
      `${this.apiUrl}/${id}/status-history`,
    );
  }

  getVerificationHistory(id: string): Observable<AdminProfileVerificationAuditDto[]> {
    return this.http.get<AdminProfileVerificationAuditDto[]>(
      `${this.apiUrl}/${id}/verification-history`,
    );
  }

  updateVerification(
    id: string,
    status: ProfileVerification,
    reason?: string,
  ): Observable<AdminProfileSummaryDto> {
    return this.http.patch<AdminProfileSummaryDto>(
      `${this.apiUrl}/${id}/verification`,
      { status, reason },
    );
  }

  updateStatus(id: string, status: ProfileState): Observable<AdminProfileSummaryDto> {
    return this.http.patch<AdminProfileSummaryDto>(`${this.apiUrl}/${id}/status`, { status });
  }

  bulkUpdateStatus(
    ids: string[],
    status: ProfileState,
    reason?: string,
  ): Observable<AdminProfileBulkResultDto> {
    return this.http.patch<AdminProfileBulkResultDto>(`${this.apiUrl}/bulk-status`, {
      ids: ids.map((id) => Number(id)),
      status,
      reason,
    });
  }
}
