import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'environments/environment';

export interface AvailableNowResponse {
  availableNow: boolean;
  availableNowUntil: string | null;
}

export interface ShareAssets {
  url: string;
  path: string;
  embedHtml?: string;
}

export interface WeeklyPreference {
  optIn: boolean;
  whatsappOptIn: boolean;
  email: string;
}

export interface PanelAnalyticsOverview {
  profileId: number;
  zoneSlug: string | null;
  visible: boolean;
  zonePosition: number | null;
  zoneTotal: number;
  viewsLast30Days: number;
  contactClicksLast30Days: number;
  benchmarkAverageClicks: number | null;
  benchmarkProfileCount: number;
  benchmarkAvailable: boolean;
  periodDays: number;
}

@Injectable({ providedIn: 'root' })
export class PanelAdApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}panel/ads`;
  private readonly publicApiUrl = `${environment.apiUrl}public/profiles`;

  publish(profileId: string): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/${profileId}/publish`, {});
  }

  pause(profileId: string): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/${profileId}/pause`, {});
  }

  resume(profileId: string): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/${profileId}/resume`, {});
  }

  shareAssets(profileId: string): Observable<ShareAssets> {
    return this.http.get<ShareAssets>(`${this.apiUrl}/${profileId}/share-assets`);
  }

  weeklyPreference(): Observable<WeeklyPreference> {
    return this.http.get<WeeklyPreference>(
      `${environment.apiUrl}panel/notifications/weekly`,
    );
  }

  setWeeklyPreference(
    optIn: boolean,
    whatsappOptIn?: boolean,
  ): Observable<WeeklyPreference> {
    const payload: { optIn: boolean; whatsappOptIn?: boolean } = { optIn };
    if (whatsappOptIn !== undefined) {
      payload.whatsappOptIn = whatsappOptIn;
    }
    return this.http.post<WeeklyPreference>(
      `${environment.apiUrl}panel/notifications/weekly`,
      payload,
    );
  }

  analytics(profileId: string): Observable<PanelAnalyticsOverview> {
    return this.http.get<PanelAnalyticsOverview>(
      `${environment.apiUrl}panel/analytics/overview`,
      { params: { profileId } },
    );
  }

  activateAvailableNow(profileId: string): Observable<AvailableNowResponse> {
    return this.http.post<AvailableNowResponse>(
      `${this.publicApiUrl}/${profileId}/available-now`,
      {},
    );
  }

  deactivateAvailableNow(profileId: string): Observable<AvailableNowResponse> {
    return this.http.delete<AvailableNowResponse>(
      `${this.publicApiUrl}/${profileId}/available-now`,
    );
  }
}
