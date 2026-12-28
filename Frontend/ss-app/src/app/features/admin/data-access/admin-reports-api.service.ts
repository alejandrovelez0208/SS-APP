import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export type ReportStatus = 'PENDING' | 'REVIEWED' | 'DISMISSED';

export interface ProfileReport {
  id: number;
  profileId: number;
  adId: number | null;
  profileName: string;
  reporterEmail: string | null;
  reason: string;
  details: string | null;
  urgent: boolean;
  ageMinutes: number;
  status: ReportStatus;
  createdAt: string;
  reviewedAt: string | null;
  reviewedBy: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminReportsApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/reports`;

  getReports(status: ReportStatus | 'ALL' = 'PENDING'): Observable<ProfileReport[]> {
    const url = status === 'ALL' ? this.apiUrl : `${this.apiUrl}?status=${status}`;
    return this.http.get<ProfileReport[]>(url);
  }

  review(
    id: number,
    status: ReportStatus,
    hideProfile: boolean,
    note?: string,
  ): Observable<ProfileReport> {
    return this.http.patch<ProfileReport>(`${this.apiUrl}/${id}`, {
      status,
      hideProfile,
      note,
    });
  }
}
