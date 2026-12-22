import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface AdminListing {
  id: number;
  profileId: number;
  title: string;
  slug: string;
  status: string;
  city: string | null;
  zoneSlug: string | null;
  moderationReason: string | null;
  updatedAt: string | null;
  coverUrl?: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminListingsApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/listings`;

  pending(): Observable<AdminListing[]> {
    const params = new HttpParams().set('status', 'PENDING_REVIEW');
    return this.http.get<AdminListing[]>(this.apiUrl, { params });
  }

  approve(id: number): Observable<AdminListing> {
    return this.http.patch<AdminListing>(`${this.apiUrl}/${id}/approve`, {});
  }

  reject(id: number, reason: string): Observable<AdminListing> {
    return this.http.patch<AdminListing>(`${this.apiUrl}/${id}/reject`, { reason });
  }
}
