import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export type TransferStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'ESCALATED';

export interface ProfileTransfer {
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

/**
 * Consentimiento y transferencia de perfiles entre cuentas.
 */
@Injectable({ providedIn: 'root' })
export class ProfilePrivacyApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  revokeConsent(profileId: number): Observable<void> {
    return this.http.post<void>(
      `${this.apiUrl}verification/profiles/${profileId}/consent/revoke`,
      {},
    );
  }

  requestTransfer(profileId: number, reason: string): Observable<ProfileTransfer> {
    return this.http.post<ProfileTransfer>(`${this.apiUrl}profile-transfers`, {
      profileId,
      reason,
    });
  }

  incoming(): Observable<ProfileTransfer[]> {
    return this.http.get<ProfileTransfer[]>(`${this.apiUrl}profile-transfers/incoming`);
  }

  outgoing(): Observable<ProfileTransfer[]> {
    return this.http.get<ProfileTransfer[]>(`${this.apiUrl}profile-transfers/outgoing`);
  }

  decide(id: number, approved: boolean, note?: string): Observable<ProfileTransfer> {
    return this.http.patch<ProfileTransfer>(`${this.apiUrl}profile-transfers/${id}/decision`, {
      approved,
      note,
    });
  }

  escalate(id: number, reason?: string): Observable<ProfileTransfer> {
    return this.http.patch<ProfileTransfer>(
      `${this.apiUrl}profile-transfers/${id}/escalation`,
      { reason },
    );
  }
}
