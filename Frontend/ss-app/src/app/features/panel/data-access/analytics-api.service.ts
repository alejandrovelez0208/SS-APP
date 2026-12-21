import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface AnalyticsDailyPoint {
  date: string;
  views: number;
  uniqueViews: number;
  contactClicks: number;
}

export interface AnalyticsDemandSlot {
  slot: number;
  views: number;
  contactClicks: number;
}

export interface AnalyticsAdMetric {
  adId: number;
  title: string;
  status: string | null;
  views: number;
  uniqueViews: number;
  contactClicks: number;
  contactRate: number;
}

export interface AnalyticsBoostImpact {
  active: boolean;
  boostedDays: number;
  boostedViews: number;
  boostedContactClicks: number;
  boostedViewsPerDay: number | null;
  nonBoostedViewsPerDay: number | null;
}

export interface AnalyticsOverview {
  profileId: number;
  zoneSlug: string | null;
  visible: boolean;
  zonePosition: number | null;
  zoneTotal: number;
  viewsLast30Days: number;
  uniqueViewsLast30Days: number;
  contactClicksLast30Days: number;
  contactRate: number;
  previousViews: number;
  previousContactClicks: number;
  viewsChangePercent: number | null;
  contactClicksChangePercent: number | null;
  benchmarkAverageClicks: number | null;
  benchmarkProfileCount: number;
  benchmarkAvailable: boolean;
  periodDays: number;
  dailySeries: AnalyticsDailyPoint[];
  weekdayDemand: AnalyticsDemandSlot[];
  hourDemand: AnalyticsDemandSlot[];
  ads: AnalyticsAdMetric[];
  boostImpact: AnalyticsBoostImpact;
}

export interface AnalyticsProfileSummary {
  rank: number;
  profileId: number;
  profileName: string;
  visible: boolean;
  zoneSlug: string | null;
  zonePosition: number | null;
  zoneTotal: number;
  views: number;
  uniqueViews: number;
  contactClicks: number;
  contactRate: number;
  benchmarkAvailable: boolean;
  benchmarkAverageClicks: number | null;
  boostActive: boolean;
}

export interface AnalyticsAccountOverview {
  analyticsEnabled: boolean;
  periodDays: number;
  views: number;
  uniqueViews: number;
  contactClicks: number;
  contactRate: number;
  previousViews: number;
  previousContactClicks: number;
  viewsChangePercent: number | null;
  contactClicksChangePercent: number | null;
  profiles: AnalyticsProfileSummary[];
}

@Injectable({ providedIn: 'root' })
export class PanelAnalyticsApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}panel/analytics`;

  overview(profileId: string | number): Observable<AnalyticsOverview> {
    const params = new HttpParams().set('profileId', String(profileId));
    return this.http.get<AnalyticsOverview>(`${this.apiUrl}/overview`, { params });
  }

  account(): Observable<AnalyticsAccountOverview> {
    return this.http.get<AnalyticsAccountOverview>(`${this.apiUrl}/account`);
  }
}
