import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { PageResponse } from '@shared/models/page.model';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export type VerificationLevel = 'ACCOUNT' | 'PROFILE';

export type VerificationRequestStatus =
  | 'PENDING'
  | 'APPROVED'
  | 'REJECTED'
  | 'EXPIRED'
  | 'CANCELLED';

export interface VerificationDocument {
  id: number;
  kind: 'DOCUMENT_FRONT' | 'DOCUMENT_BACK' | 'SELFIE';
  contentType: string | null;
  sizeBytes: number | null;
}

export interface AdminVerification {
  id: number;
  level: VerificationLevel;
  status: VerificationRequestStatus;
  documentType: string | null;
  profileId: number | null;
  profileName: string | null;
  accountName: string | null;
  accountEmail: string | null;
  submittedAt: string;
  reviewedAt: string | null;
  reviewedBy: string | null;
  rejectionReason: string | null;
  escalated: boolean;
  escalatedAt: string | null;
  escalatedBy: string | null;
  escalationReason: string | null;
  documents: VerificationDocument[] | null;
}

@Injectable({ providedIn: 'root' })
export class AdminVerificationsApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/verifications`;

  getPage(
    page: number,
    size: number,
    status: VerificationRequestStatus | 'ALL' = 'PENDING',
    level: VerificationLevel | 'ALL' = 'ALL',
    escalated: 'ALL' | 'ONLY' = 'ALL',
    search = '',
  ): Observable<PageResponse<AdminVerification>> {
    let params = new HttpParams().set('page', page).set('size', size);

    if (status !== 'ALL') {
      params = params.set('status', status);
    }
    if (level !== 'ALL') {
      params = params.set('level', level);
    }
    if (escalated === 'ONLY') {
      params = params.set('escalated', true);
    }
    if (search.trim()) {
      params = params.set('search', search.trim());
    }

    return this.http.get<PageResponse<AdminVerification>>(this.apiUrl, { params });
  }

  getDetail(id: number): Observable<AdminVerification> {
    return this.http.get<AdminVerification>(`${this.apiUrl}/${id}`);
  }

  getDocument(requestId: number, documentId: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${requestId}/documents/${documentId}`, {
      responseType: 'blob',
    });
  }

  decide(
    id: number,
    status: Extract<VerificationRequestStatus, 'APPROVED' | 'REJECTED'>,
    reason?: string,
  ): Observable<AdminVerification> {
    return this.http.patch<AdminVerification>(`${this.apiUrl}/${id}/decision`, { status, reason });
  }

  escalate(id: number, reason?: string): Observable<AdminVerification> {
    return this.http.patch<AdminVerification>(`${this.apiUrl}/${id}/escalation`, { reason });
  }
}
