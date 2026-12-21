import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'environments/environment';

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

export type AdStatus = 'DRAFT' | 'PENDING_REVIEW' | 'ACTIVE' | 'PAUSED' | 'REJECTED';

export interface AdTemplate {
  id: number;
  title: string;
  summary: string;
  description: string;
  sortOrder?: number;
  active?: boolean;
}

export interface AdCompletionStep {
  code: string;
  done: boolean;
}

export interface AdDto {
  id: number;
  profileId: number;
  title: string;
  slug: string;
  status: AdStatus;
  city: string | null;
  zoneSlug: string | null;
  summary: string | null;
  description: string | null;
  priceFrom: number | null;
  currency: string;
  availableAllDay: boolean;
  scheduleFrom: string | null;
  scheduleTo: string | null;
  coverPhotoId: number | null;
  coverUrl?: string | null;
  publishedAt: string | null;
  moderationReason: string | null;
  createdAt: string;
  updatedAt: string;
  photoIds: number[];
  serviceIds: number[];
  modalityIds: number[];
  hairColor?: string | null;
  heightCm?: number | null;
  weightKg?: number | null;
  orientation?: string | null;
  bustCm?: number | null;
  waistCm?: number | null;
  hipsCm?: number | null;
  completion?: number;
  completionSteps?: AdCompletionStep[];
}

export interface PanelAdList {
  planName: string;
  activeLimit: number;
  activeCount: number;
  draftLimit: number;
  draftCount: number;
  canCreate: boolean;
  createBlockedReason: string | null;
  analyticsEnabled?: boolean;
  ads: Array<{
    ad: AdDto;
    viewsLast30Days: number;
    contactClicksLast30Days: number;
  }>;
}

export interface AdPhotoCandidate {
  id: number;
  url: string;
  moderationStatus: 'PENDING' | 'APPROVED' | 'REJECTED';
  rejectionReason: string | null;
  sortOrder: number;
  cover: boolean;
  photosVerified: boolean;
}

export interface AdPayload {
  profileId?: number | null;
  title?: string;
  city?: string;
  zoneSlug?: string;
  summary?: string;
  description?: string;
  priceFrom?: number | null;
  currency?: string;
  availableAllDay?: boolean;
  scheduleFrom?: string | null;
  scheduleTo?: string | null;
  coverPhotoId?: number | null;
  photoIds?: number[];
  serviceIds?: number[];
  modalityIds?: number[];
  hairColor?: string | null;
  heightCm?: number | null;
  weightKg?: number | null;
  orientation?: string | null;
  bustCm?: number | null;
  waistCm?: number | null;
  hipsCm?: number | null;
  refreshFromProfile?: boolean;
}

@Injectable({ providedIn: 'root' })
export class PanelAdApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}panel/listings`;
  private readonly publicApiUrl = `${environment.apiUrl}public/listings`;

  list(): Observable<PanelAdList> {
    return this.http.get<PanelAdList>(this.apiUrl);
  }

  create(payload: AdPayload): Observable<AdDto> {
    return this.http.post<AdDto>(this.apiUrl, payload);
  }

  get(id: string): Observable<AdDto> {
    return this.http.get<AdDto>(`${this.apiUrl}/${id}`);
  }

  update(id: string, payload: AdPayload): Observable<AdDto> {
    return this.http.put<AdDto>(`${this.apiUrl}/${id}`, payload);
  }

  publish(id: string): Observable<AdDto> {
    return this.http.post<AdDto>(`${this.apiUrl}/${id}/publish`, {});
  }

  pause(id: string): Observable<AdDto> {
    return this.http.post<AdDto>(`${this.apiUrl}/${id}/pause`, {});
  }

  resume(id: string): Observable<AdDto> {
    return this.http.post<AdDto>(`${this.apiUrl}/${id}/resume`, {});
  }

  duplicate(id: string): Observable<AdDto> {
    return this.http.post<AdDto>(`${this.apiUrl}/${id}/duplicate`, {});
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  refreshFromProfile(id: string): Observable<AdDto> {
    return this.http.post<AdDto>(`${this.apiUrl}/${id}/refresh-from-profile`, {});
  }

  photoCandidates(id: string): Observable<AdPhotoCandidate[]> {
    return this.http.get<AdPhotoCandidate[]>(`${this.apiUrl}/${id}/photos-candidates`);
  }

  shareAssets(id: string): Observable<ShareAssets> {
    return this.http.get<ShareAssets>(`${this.apiUrl}/${id}/share-assets`);
  }

  adTemplates(): Observable<AdTemplate[]> {
    return this.http.get<AdTemplate[]>(`${environment.apiUrl}panel/ad-templates`);
  }

  preview(id: string): Observable<unknown> {
    return this.http.get(`${this.apiUrl}/${id}/preview`);
  }

  weeklyPreference(): Observable<WeeklyPreference> {
    return this.http.get<WeeklyPreference>(`${environment.apiUrl}panel/notifications/weekly`);
  }

  setWeeklyPreference(optIn: boolean, whatsappOptIn?: boolean): Observable<WeeklyPreference> {
    const payload: { optIn: boolean; whatsappOptIn?: boolean } = { optIn };
    if (whatsappOptIn !== undefined) {
      payload.whatsappOptIn = whatsappOptIn;
    }
    return this.http.post<WeeklyPreference>(
      `${environment.apiUrl}panel/notifications/weekly`,
      payload,
    );
  }

  activateAvailableNow(profileId: string): Observable<{ availableNow: boolean; availableNowUntil: string | null }> {
    return this.http.post<{ availableNow: boolean; availableNowUntil: string | null }>(
      `${environment.apiUrl}public/profiles/${profileId}/available-now`,
      {},
    );
  }

  deactivateAvailableNow(profileId: string): Observable<{ availableNow: boolean; availableNowUntil: string | null }> {
    return this.http.delete<{ availableNow: boolean; availableNowUntil: string | null }>(
      `${environment.apiUrl}public/profiles/${profileId}/available-now`,
    );
  }
}
