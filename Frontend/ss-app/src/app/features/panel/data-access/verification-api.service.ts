import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export type VerificationDocumentType = 'CEDULA_CIUDADANIA' | 'CEDULA_EXTRANJERIA' | 'PASAPORTE';

export interface VerificationRequest {
  id: number;
  level: 'ACCOUNT' | 'PROFILE';
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'EXPIRED' | 'CANCELLED';
  provider: string | null;
  ageVerified: boolean;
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
  appealStatus: string | null;
  documents: unknown[] | null;
}

export interface VerificationOverview {
  accountVerified: boolean;
  profileVerificationAvailable: boolean;
  pendingCount: number;
  supportWhatsapp: string | null;
  verifiedProfileIds: number[];
  requests: VerificationRequest[];
}

export interface DiditSession {
  sessionId: string;
  url: string;
}

export interface VerificationUpload {
  documentType: VerificationDocumentType;
  birthDate: string;
  documentFront: File;
  documentBack?: File | null;
  selfie: File;
  consentVersion?: string;
}

@Injectable({ providedIn: 'root' })
export class VerificationApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}verification`;

  getOverview(): Observable<VerificationOverview> {
    return this.http.get<VerificationOverview>(`${this.apiUrl}/me`);
  }

  submitAccount(upload: VerificationUpload): Observable<VerificationRequest> {
    return this.http.post<VerificationRequest>(
      `${this.apiUrl}/account`,
      this.toFormData(upload),
    );
  }

  submitProfile(profileId: number, upload: VerificationUpload): Observable<VerificationRequest> {
    return this.http.post<VerificationRequest>(
      `${this.apiUrl}/profiles/${profileId}`,
      this.toFormData(upload),
    );
  }

  createDiditSession(profileId?: number): Observable<DiditSession> {
    return this.http.post<DiditSession>(`${this.apiUrl}/didit/session`, {
      profileId: profileId ?? null,
    });
  }

  checkAge(file: File, profileId?: number): Observable<{ result: string; age: number | null }> {
    const form = new FormData();
    form.append('file', file);
    if (profileId) {
      form.append('profileId', String(profileId));
    }
    return this.http.post<{ result: string; age: number | null }>(
      `${this.apiUrl}/age`,
      form,
    );
  }

  refreshDidit(requestId: number): Observable<VerificationRequest> {
    return this.http.post<VerificationRequest>(`${this.apiUrl}/didit/refresh`, { requestId });
  }

  submitAppeal(requestId: number, reason: string): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/requests/${requestId}/appeal`, { reason });
  }

  private toFormData(upload: VerificationUpload): FormData {
    const form = new FormData();
    form.append('documentType', upload.documentType);
    form.append('birthDate', upload.birthDate);
    form.append('documentFront', upload.documentFront);
    if (upload.documentBack) {
      form.append('documentBack', upload.documentBack);
    }
    form.append('selfie', upload.selfie);
    if (upload.consentVersion) {
      form.append('consentVersion', upload.consentVersion);
    }
    return form;
  }
}
