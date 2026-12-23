import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable, map } from 'rxjs';
import {
  PublicProfileDetail,
  PublicProfileDetailDto,
  PublicProfileFilters,
  PublicProfilePageDto,
  PublicProfileShowcase,
  PublicProfileShowcaseDto,
  PublicProfileSummary,
  ZoneDto,
} from '../models/public-profile.model';
import {
  toPublicProfileDetail,
  toPublicProfilePage,
  toPublicProfileShowcase,
} from './public-profile.mapper';

export interface PublicProfilePage {
  content: PublicProfileSummary[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

@Injectable({ providedIn: 'root' })
export class PublicProfileApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}public/listings`;

  search(
    filters: PublicProfileFilters,
    page: number,
    size: number,
  ): Observable<PublicProfilePage> {
    let params = new HttpParams().set('page', page).set('size', size);

    if (filters.search.trim()) {
      params = params.set('search', filters.search.trim());
    }
    if (filters.city.trim()) {
      params = params.set('city', filters.city.trim());
    }
    if (filters.gender) {
      params = params.set('gender', filters.gender);
    }
    if (filters.serviceId) {
      params = params.set('serviceId', filters.serviceId);
    }
    if (filters.modalityId) {
      params = params.set('modalityId', filters.modalityId);
    }
    if (filters.zone?.trim()) {
      params = params.set('zone', filters.zone.trim());
    }
    if (filters.availableNow) {
      params = params.set('availableNow', 'true');
    }

    return this.http
      .get<PublicProfilePageDto>(this.apiUrl, { params })
      .pipe(map(toPublicProfilePage));
  }

  getById(id: string): Observable<PublicProfileDetail> {
    return this.http
      .get<PublicProfileDetailDto>(`${this.apiUrl}/by-profile/${id}`)
      .pipe(map(toPublicProfileDetail));
  }

  getBySlug(slug: string): Observable<PublicProfileDetail> {
    return this.http
      .get<PublicProfileDetailDto>(`${this.apiUrl}/slug/${slug}`)
      .pipe(map(toPublicProfileDetail));
  }

  getPreview(id: string): Observable<PublicProfileDetail> {
    return this.http
      .get<PublicProfileDetailDto>(`${environment.apiUrl}panel/listings/${id}/preview`)
      .pipe(map(toPublicProfileDetail));
  }

  getProfileShowcase(id: string): Observable<PublicProfileShowcase> {
    return this.http
      .get<PublicProfileShowcaseDto>(`${environment.apiUrl}public/profiles/${id}/showcase`)
      .pipe(map(toPublicProfileShowcase));
  }

  contactUrl(id: string, channel: 'WHATSAPP' | 'TELEGRAM' = 'WHATSAPP'): string {
    return `${this.apiUrl}/${id}/contact?channel=${channel}`;
  }

  recordView(id: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/${id}/view`, {});
  }

  recordGalleryOpen(id: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/${id}/gallery-view`, {});
  }

  recordProfileGalleryOpen(id: string): Observable<void> {
    return this.http.post<void>(
      `${environment.apiUrl}public/profiles/${id}/showcase/gallery-view`,
      {},
    );
  }

  profileContactUrl(id: string, channel: 'WHATSAPP' | 'TELEGRAM' = 'WHATSAPP'): string {
    return `${environment.apiUrl}public/profiles/${id}/showcase/contact?channel=${channel}`;
  }

  zones(): Observable<ZoneDto[]> {
    return this.http.get<ZoneDto[]>(`${environment.apiUrl}public/zones`);
  }

  report(id: string, reason: string, details?: string): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/${id}/report`, { reason, details });
  }

  block(id: string): Observable<unknown> {
    return this.http.post(`${environment.apiUrl}profiles/${id}/block`, {});
  }

  unblock(id: string): Observable<unknown> {
    return this.http.delete(`${environment.apiUrl}profiles/${id}/block`);
  }

  getBlockedIds(): Observable<string[]> {
    return this.http.get<number[]>(`${environment.apiUrl}profiles/blocked`).pipe(
      map((ids) => ids.map(String)),
    );
  }
}
