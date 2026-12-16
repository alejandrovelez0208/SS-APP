import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'environments/environment';

export interface ProfileApiPhoto {
  id: number;
  url: string;
  isCover: boolean;
  sortOrder: number;
  moderationStatus: string;
  visibility: string;
  rejectionReason?: string | null;
}

export interface ProfileApiResponse {
  id: number;
  profileName: string;
  adTitle?: string | null;
  adSlug?: string | null;
  adStatus?: string | null;
  adPublishedAt?: string | null;
  availableNowUntil?: string | null;
  gender: string;
  age: number;
  hairColor: string | null;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string | null;
  country: string | null;
  city: string | null;
  zoneSlug: string | null;
  phoneCountryCode: string | null;
  phoneNumber: string | null;
  availableAllDay: boolean;
  scheduleFrom: string | null;
  scheduleTo: string | null;
  website: string | null;
  basicRate: number | null;
  currency: string;
  serviceIds: number[];
  departureIds: number[];
  channelIds: number[];
  modalityIds: number[];
  status: string;
  verificationStatus: string;
  completedAt: string | null;
  complete: boolean;
  updatedAt?: string;
  headline: string | null;
  headlineEn?: string | null;
  aboutShort: string | null;
  aboutShortEn?: string | null;
  aboutLong: string | null;
  bustCm: number | null;
  waistCm: number | null;
  hipsCm: number | null;
  photos: ProfileApiPhoto[];
}

export interface ProfileReadinessStep {
  code: string;
  done: boolean;
  required: boolean;
}

export interface ProfileReadiness {
  visible: boolean;
  zoneVisible: boolean;
  completeness: number;
  blockers: string[];
  recommendations: string[];
  steps: ProfileReadinessStep[];
}

export interface ProfileUpdatePayload {
  profileName?: string;
  adTitle?: string;
  headlineEn?: string;
  aboutShortEn?: string;
  gender?: string;
  age?: number;
  hairColor?: string;
  heightCm?: number;
  weightKg?: number;
  orientation?: string;
  country?: string;
  city?: string;
  zoneSlug?: string;
  phoneCountryCode?: string;
  phoneNumber?: string;
  availableAllDay?: boolean;
  scheduleFrom?: string;
  scheduleTo?: string;
  website?: string;
  basicRate?: number;
  currency?: string;
  serviceIds?: number[];
  departureIds?: number[];
  channelIds?: number[];
  modalityIds?: number[];
  headline?: string;
  aboutShort?: string;
  aboutLong?: string;
  bustCm?: number | null;
  waistCm?: number | null;
  hipsCm?: number | null;
}

/**
 * API del perfil del usuario autenticado.
 * Compartida por el registro (guardado progresivo) y el panel.
 */
@Injectable({ providedIn: 'root' })
export class ProfileApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}profiles`;

  getMe(): Observable<ProfileApiResponse> {
    return this.http.get<ProfileApiResponse>(`${this.apiUrl}/me`);
  }

  getReadiness(profileId?: string): Observable<ProfileReadiness> {
    let params = new HttpParams();
    if (profileId) {
      params = params.set('profileId', profileId);
    }
    return this.http.get<ProfileReadiness>(`${this.apiUrl}/readiness`, { params });
  }

  getProfiles(): Observable<ProfileApiResponse[]> {
    return this.http.get<ProfileApiResponse[]>(this.apiUrl);
  }

  createProfile(profileName: string): Observable<ProfileApiResponse> {
    return this.http.post<ProfileApiResponse>(this.apiUrl, { profileName });
  }

  updateProfile(id: string, payload: ProfileUpdatePayload): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/${id}`, payload);
  }

  completeProfile(id: string): Observable<ProfileApiResponse> {
    return this.http.post<ProfileApiResponse>(`${this.apiUrl}/${id}/complete`, {});
  }

  updateProfileStatus(id: string, status: string): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/${id}/status`, { status });
  }

  uploadProfileVideo(id: string, file: File): Observable<unknown> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post(`${this.apiUrl}/${id}/video`, body);
  }

  addProfilePhoto(id: string, file: File): Observable<ProfileApiResponse> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<ProfileApiResponse>(`${this.apiUrl}/${id}/photos`, body);
  }

  removeProfilePhoto(id: string, photoId: string): Observable<ProfileApiResponse> {
    return this.http.delete<ProfileApiResponse>(`${this.apiUrl}/${id}/photos/${photoId}`);
  }

  setProfileCover(id: string, photoId: string): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/${id}/photos/${photoId}/cover`, {});
  }

  updateMe(payload: ProfileUpdatePayload): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/me`, payload);
  }

  completeMe(): Observable<ProfileApiResponse> {
    return this.http.post<ProfileApiResponse>(`${this.apiUrl}/me/complete`, {});
  }

  updateStatus(status: string): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/me/status`, { status });
  }

  addPhoto(file: File): Observable<ProfileApiResponse> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<ProfileApiResponse>(`${this.apiUrl}/me/photos`, body);
  }

  removePhoto(photoId: string): Observable<ProfileApiResponse> {
    return this.http.delete<ProfileApiResponse>(`${this.apiUrl}/me/photos/${photoId}`);
  }

  setCover(photoId: string): Observable<ProfileApiResponse> {
    return this.http.patch<ProfileApiResponse>(`${this.apiUrl}/me/photos/${photoId}/cover`, {});
  }
}
