import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface AdminZone {
  id: number;
  slug: string;
  name: string;
  city: string;
  citySlug: string;
  active: boolean;
  seoTitle: string | null;
  seoDescription: string | null;
  introText: string | null;
  profileCount: number;
}

@Injectable({ providedIn: 'root' })
export class AdminZonesApiService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}admin/zones`;

  listZones(): Observable<AdminZone[]> {
    return this.http.get<AdminZone[]>(this.url);
  }

  setActive(id: number, active: boolean): Observable<AdminZone> {
    return this.http.patch<AdminZone>(`${this.url}/${id}/active`, { active });
  }
}
