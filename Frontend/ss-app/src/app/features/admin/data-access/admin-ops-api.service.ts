import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface AdminToday {
  pendingOrders: number;
  pendingReports: number;
  urgentReports: number;
  pendingPhotos: number;
  pendingVideos: number;
  pendingVerifications: number;
  pendingListings: number;
  stuckAccounts: number;
  stuck: Array<{ accountId: number; userName: string; lastStep: string }>;
}

export interface DiditBalance {
  balanceChecks: number | null;
  creditExpiresAt: string | null;
  lowBalanceThreshold: number;
  lowBalance: boolean;
  creditExpiringSoon: boolean;
  lastFailureAt: string | null;
  lastFailureMessage: string | null;
}

export interface FunnelStep {
  event: string;
  accounts: number;
  conversionFromPrevious: number | null;
}

export interface FunnelOverview {
  steps: FunnelStep[];
  signupStarted: number;
  profilePublished: number;
  signupToPublishedRate: number;
  alert: boolean;
  alertThreshold: number;
  periodDays: number | null;
  accountType: string | null;
  zone: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminOpsApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  today(): Observable<AdminToday> {
    return this.http.get<AdminToday>(`${this.base}admin/ops/today`);
  }

  funnel(days: number | null, accountType: string, zone: string): Observable<FunnelOverview> {
    let params = new HttpParams();
    if (days) params = params.set('days', String(days));
    if (accountType) params = params.set('accountType', accountType);
    if (zone.trim()) params = params.set('zone', zone.trim());
    return this.http.get<FunnelOverview>(`${this.base}admin/funnel`, { params });
  }

  diditBalance(): Observable<DiditBalance> {
    return this.http.get<DiditBalance>(`${this.base}admin/didit/balance`);
  }

  updateDiditBalance(balanceChecks: number | null, creditExpiresAt: string): Observable<DiditBalance> {
    return this.http.put<DiditBalance>(`${this.base}admin/didit/balance`, {
      balanceChecks,
      creditExpiresAt,
    });
  }
}
